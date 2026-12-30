package els.inuz.tools.runtime.logging;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;

import java.io.IOException;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Single owner for all registered streams, with byte quotas and closed-segment eviction. */
public final class LogWriter implements AutoCloseable {
    private record Segment(Path file, String stream, Instant ended, String run, long sequence) {}

    private static final class Stream {
        final LogSchedule schedule;
        Path active;

        Stream(LogSchedule schedule) {
            this.schedule = schedule;
        }
    }

    private final Settings settings;
    private final Path root;
    private final String run = UUID.randomUUID().toString().substring(0, 8);
    private final FileChannel lockChannel;
    private final FileLock lock;
    private final Map<String, Stream> streams = new HashMap<>();
    private final Set<Path> active = new HashSet<>();
    private final java.time.Clock clock;
    private final java.util.function.LongSupplier monotonic;
    private final List<String> secrets = new ArrayList<>();
    private long sequence;
    private Instant lastObserved;
    private boolean clockWarning;

    public LogWriter(Settings settings) throws IOException {
        this(settings, Clock.systemUTC(), System::nanoTime);
    }

    public LogWriter(Settings settings, Clock clock, java.util.function.LongSupplier monotonic)
            throws IOException {
        this.settings = settings;
        this.clock = clock;
        this.monotonic = monotonic;
        root = settings.path("INUZ_LOG_ROOT");
        PrivateFiles.directory(root);
        Path lockPath = root.resolve(".writer.lock");
        PrivateFiles.noLinks(lockPath);
        lockChannel =
                FileChannel.open(
                        lockPath,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE,
                        LinkOption.NOFOLLOW_LINKS);
        FileLock acquired;
        try {
            acquired = lockChannel.tryLock();
        } catch (OverlappingFileLockException e) {
            acquired = null;
        }
        if (acquired == null) {
            lockChannel.close();
            throw new RuntimeFailure("INUZ-LOGGING-E0005", 5, "");
        }
        lock = acquired;
        try {
            Path owner = root.resolve(".owner");
            String identity = settings.get("INUZ_PROJECT_NAME") + "\n" + settings.file() + "\n";
            if (Files.exists(owner) && !Files.readString(owner).equals(identity))
                throw new RuntimeFailure("INUZ-LOGGING-E0005", 5, "");
            PrivateFiles.write(owner, identity);
            for (String prefix : List.of("INUZ_DB", "INUZ_DB_MIGRATION")) {
                if (!settings.get(prefix + "_PASSWORD").isEmpty()
                        || !settings.get(prefix + "_PASSWORD_FILE").isEmpty())
                    secrets.add(settings.password(prefix));
            }
            for (Segment old : segments()) {
                sequence = Math.max(sequence, old.sequence());
            }
        } catch (IOException | RuntimeException e) {
            lock.release();
            lockChannel.close();
            throw e;
        }
    }

    public synchronized void write(LogEvent event) throws IOException {
        if (rank(event.severity()) < rank(settings.get("INUZ_LOG_MIN_LEVEL"))) return;
        Set<String> registered = Set.of(settings.get("INUZ_LOG_PACKAGES").split(","));
        String owner = registered.contains(event.owner()) ? event.owner() : "unclassified";
        String name = settings.get("INUZ_LOG_ROUTING").equals("single") ? "single" : owner;
        String policy = name.equals("single") || name.equals("unclassified") ? "" : owner;
        Instant now = clock.instant();
        long nanos = monotonic.getAsLong();
        Stream stream =
                streams.computeIfAbsent(
                        name, k -> new Stream(new LogSchedule(settings, policy, now, nanos)));
        if (lastObserved != null && now.isBefore(lastObserved) && !clockWarning) {
            System.err.println("[LOGGING-WARN] INUZ-LOGGING-W0002 Wall clock moved backwards.");
            clockWarning = true;
        }
        if (lastObserved == null || now.isAfter(lastObserved)) {
            lastObserved = now;
            clockWarning = false;
        }
        if (stream.schedule.expired(now, nanos)) {
            finish(stream, now);
            stream.schedule.advance(now, nanos);
        }
        byte[] bytes = encode(event, now);
        long fileThreshold =
                threshold(
                        settings.logNumber(policy, "MAX_FILE_BYTES"),
                        settings.logNumber(policy, "OVERWRITE_THRESHOLD_PERCENT"));
        if (stream.active != null
                && Files.size(stream.active) > 0
                && Files.size(stream.active) + bytes.length >= fileThreshold) finish(stream, now);
        if (stream.active == null) {
            Path directory =
                    root.resolve(name.equals("single") ? "single" : name.replace('.', '/'))
                            .resolve(stream.schedule.date());
            PrivateFiles.directory(directory);
            Path file =
                    directory.resolve(
                            stream.schedule.filenamePrefix()
                                    + "_"
                                    + run
                                    + "_"
                                    + String.format("%06d", ++sequence)
                                    + ".log");
            // Close and evict owned segments before publishing a new active segment.
            reserve(
                    name,
                    policy,
                    bytes.length + metadata(name, now).getBytes(StandardCharsets.UTF_8).length,
                    1);
            PrivateFiles.write(file, "");
            PrivateFiles.write(meta(file), metadata(name, now));
            stream.active = file;
            active.add(file);
        } else reserve(name, policy, bytes.length, 0);
        if (Files.size(stream.active) + bytes.length > settings.logNumber(policy, "MAX_FILE_BYTES"))
            throw new RuntimeFailure("INUZ-LOGGING-E0002", 3, "");
        try (var channel =
                FileChannel.open(
                        stream.active,
                        StandardOpenOption.WRITE,
                        StandardOpenOption.APPEND,
                        LinkOption.NOFOLLOW_LINKS)) {
            var buffer = java.nio.ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            // Flush to the filesystem; this is not a power-loss durability guarantee.
        }
        if (settings.bool("INUZ_LOG_CONSOLE_ENABLED"))
            System.err.print(new String(bytes, StandardCharsets.UTF_8));
    }

    private byte[] encode(LogEvent event, Instant now) {
        String message = event.message();
        for (String secret : secrets) message = message.replace(secret, "<redacted>");
        message =
                message.replaceAll(
                        "(?i)(password|authorization|token|secret|private[_"
                                + " -]?key)(\\s*[:=]\\s*)\\S+",
                        "$1$2<redacted>");
        int limit = settings.integer("INUZ_LOG_MAX_EVENT_BYTES");
        String encoded = event.encoded(settings, run, now, message, false);
        if (encoded.getBytes(StandardCharsets.UTF_8).length <= limit)
            return encoded.getBytes(StandardCharsets.UTF_8);
        int low = 0, high = message.length();
        while (low < high) {
            int middle = (low + high + 1) / 2;
            if (event.encoded(settings, run, now, message.substring(0, middle), true)
                            .getBytes(StandardCharsets.UTF_8)
                            .length
                    <= limit) low = middle;
            else high = middle - 1;
        }
        if (low > 0 && Character.isHighSurrogate(message.charAt(low - 1))) low--;
        encoded = event.encoded(settings, run, now, message.substring(0, low), true);
        if (encoded.getBytes(StandardCharsets.UTF_8).length > limit)
            throw new RuntimeFailure("INUZ-LOGGING-E0003", 3, "");
        System.err.println("[LOGGING-WARN] INUZ-LOGGING-W0001 Log message was truncated.");
        return encoded.getBytes(StandardCharsets.UTF_8);
    }

    private void reserve(String name, String policy, long extra, int extraFiles)
            throws IOException {
        long localThreshold =
                threshold(
                        settings.logNumber(policy, "MAX_TOTAL_BYTES"),
                        settings.logNumber(policy, "OVERWRITE_THRESHOLD_PERCENT"));
        long globalThreshold =
                threshold(
                        settings.number("INUZ_LOG_ROOT_MAX_BYTES"),
                        settings.number("INUZ_LOG_OVERWRITE_THRESHOLD_PERCENT"));
        while (true) {
            List<Segment> segments = segments();
            long local = 0, total = 0;
            int count = 0;
            for (Segment segment : segments) {
                long size = Files.size(segment.file()) + Files.size(meta(segment.file()));
                total += size;
                if (segment.stream().equals(name)) {
                    local += size;
                    count++;
                }
            }
            boolean localFull =
                    local + extra >= localThreshold
                            || count + extraFiles
                                    > settings.logNumber(policy, "MAX_FILES_PER_STREAM");
            boolean globalFull = total + extra >= globalThreshold;
            if (!localFull && !globalFull) return;
            if (settings.get("INUZ_LOG_RETENTION_MODE").equals("stop"))
                throw new RuntimeFailure("INUZ-LOGGING-E0002", 3, "");
            Segment victim =
                    segments.stream()
                            .filter(s -> !active.contains(s.file()))
                            .filter(s -> !localFull || s.stream().equals(name))
                            .min(
                                    Comparator.comparing(Segment::ended)
                                            .thenComparing(Segment::run)
                                            .thenComparingLong(Segment::sequence))
                            .orElseThrow(() -> new RuntimeFailure("INUZ-LOGGING-E0002", 3, ""));
            PrivateFiles.noLinks(victim.file());
            PrivateFiles.noLinks(meta(victim.file()));
            Files.delete(victim.file());
            Files.delete(meta(victim.file()));
        }
    }

    private List<Segment> segments() throws IOException {
        List<Segment> result = new ArrayList<>();
        try (var files = Files.walk(root)) {
            for (Path meta : files.filter(p -> p.toString().endsWith(".log.meta")).toList()) {
                if (Files.isSymbolicLink(meta)
                        || !Files.isRegularFile(meta, LinkOption.NOFOLLOW_LINKS)) continue;
                Path file = Path.of(meta.toString().substring(0, meta.toString().length() - 5));
                PrivateFiles.noLinks(file);
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    throw new RuntimeFailure("INUZ-LOGGING-E0005", 5, "");
                Properties data = new Properties();
                try (var reader = Files.newBufferedReader(meta, StandardCharsets.UTF_8)) {
                    data.load(reader);
                }
                if (!settings.get("INUZ_PROJECT_NAME").equals(data.getProperty("owner"))) continue;
                try {
                    String stream = data.getProperty("stream"), runId = data.getProperty("run");
                    if (!(stream.equals("single")
                                    || stream.equals("unclassified")
                                    || Set.of(settings.get("INUZ_LOG_PACKAGES").split(","))
                                            .contains(stream))
                            || !runId.matches("[a-f0-9]{8}")
                            || !file.getFileName().toString().matches("[a-zA-Z0-9_+.-]+\\.log"))
                        throw new IllegalArgumentException();
                    result.add(
                            new Segment(
                                    file,
                                    stream,
                                    Instant.parse(data.getProperty("ended")),
                                    runId,
                                    Long.parseLong(data.getProperty("sequence"))));
                } catch (RuntimeException e) {
                    throw new RuntimeFailure("INUZ-LOGGING-E0005", 5, "");
                }
            }
        }
        return result;
    }

    private String metadata(String stream, Instant ended) {
        return "owner="
                + settings.get("INUZ_PROJECT_NAME")
                + "\nstream="
                + stream
                + "\nended="
                + ended
                + "\nrun="
                + run
                + "\nsequence="
                + sequence
                + "\n";
    }

    private void finish(Stream stream, Instant now) throws IOException {
        if (stream.active == null) return;
        Properties data = new Properties();
        try (var reader = Files.newBufferedReader(meta(stream.active))) {
            data.load(reader);
        }
        String name = data.getProperty("stream");
        String text =
                "owner="
                        + settings.get("INUZ_PROJECT_NAME")
                        + "\nstream="
                        + name
                        + "\nended="
                        + now
                        + "\nrun="
                        + data.getProperty("run")
                        + "\nsequence="
                        + data.getProperty("sequence")
                        + "\n";
        PrivateFiles.write(meta(stream.active), text);
        active.remove(stream.active);
        stream.active = null;
    }

    private static Path meta(Path path) {
        return path.resolveSibling(path.getFileName() + ".meta");
    }

    private static int rank(String level) {
        return switch (level) {
            case "WARN" -> 1;
            case "ERROR" -> 2;
            default -> 0;
        };
    }

    public static long threshold(long size, long percentage) {
        return size / 100 * percentage + (size % 100) * percentage / 100;
    }

    @Override
    public synchronized void close() throws IOException {
        try {
            for (Stream stream : streams.values()) finish(stream, clock.instant());
        } finally {
            lock.release();
            lockChannel.close();
        }
    }
}
