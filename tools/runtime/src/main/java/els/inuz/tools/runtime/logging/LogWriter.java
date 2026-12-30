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

/**
 * Single collector-owned file writer with stream/root byte budgets and closed-segment eviction.
 *
 * <p>Normal producers use LogTransport, not a writer per package. Construction creates/prepares the
 * private root, checks project/settings ownership and takes an exclusive writer lock. Keep the
 * writer in try-with-resources. Acknowledged writes reach the filesystem API, not a power-loss
 * durability guarantee. Retention removes only recognized closed segments belonging to this root
 * owner.
 */
public final class LogWriter implements AutoCloseable {
    /**
     * Validated owned segment metadata used to account bytes and select retention victims.
     *
     * @param file the existing data-file path paired with a .meta sidecar
     * @param stream the stable stream category of the segment
     * @param ended the recorded closure/last metadata instant used in retention ordering
     * @param run the owning writer run suffix
     * @param sequence the run's segment sequence used as a deterministic tie-breaker
     */
    private record Segment(Path file, String stream, Instant ended, String run, long sequence) {}

    /** Mutable writer-owned state for one output stream, accessed under the writer monitor. */
    private static final class Stream {
        /** The period scheduler selected for this stream's effective logging policy. */
        final LogSchedule schedule;

        /** The current append path, or null when a new segment must be created. */
        Path active;

        /**
         * Associates a schedule with an initially inactive output stream; files are created only on
         * a write.
         */
        Stream(LogSchedule schedule) {
            this.schedule = schedule;
        }
    }

    /** The immutable logging policy and permitted secret sources for this writer run. */
    private final Settings settings;

    /** The private absolute log root prepared during construction. */
    private final Path root;

    /** The eight-hex-character run suffix distinguishing segment names. */
    private final String run = UUID.randomUUID().toString().substring(0, 8);

    /** The open channel that keeps the writer ownership lock alive. */
    private final FileChannel lockChannel;

    /** The acquired exclusive lock released by close(). */
    private final FileLock lock;

    /**
     * Per-output-stream active segment and rotation schedule, guarded by synchronized write/close.
     */
    private final Map<String, Stream> streams = new HashMap<>();

    /** Paths currently being appended; retention cannot select them as victims. */
    private final Set<Path> active = new HashSet<>();

    /** The wall clock used for observation metadata and calendar policies. */
    private final java.time.Clock clock;

    /** The independent monotonic clock used by elapsed rotation policies. */
    private final java.util.function.LongSupplier monotonic;

    /**
     * Configured database secret values captured for exact-value redaction; never display this
     * collection.
     */
    private final List<String> secrets = new ArrayList<>();

    /** The maximum recognized segment sequence, incremented for every new segment. */
    private long sequence;

    /** The latest forward wall instant used to notice a backward clock movement. */
    private Instant lastObserved;

    /** Whether the current backward-clock episode has already emitted its warning. */
    private boolean clockWarning;

    /**
     * Acquires writer ownership using the system UTC clock and System.nanoTime.
     *
     * @param settings the validated selected configuration
     * @throws IOException if private root preparation or ownership files cannot be used
     * @throws RuntimeFailure if another writer/owner already controls the root
     */
    public LogWriter(Settings settings) throws IOException {
        this(settings, Clock.systemUTC(), System::nanoTime);
    }

    /**
     * Acquires writer ownership, reads configured redaction secrets and recovers the highest known
     * segment sequence. Explicit clocks support deterministic fixtures.
     *
     * @param settings the validated selected configuration
     * @param clock the wall clock for metadata/calendar boundaries
     * @param monotonic the independent elapsed-time nanosecond supplier
     * @throws IOException if file/lock operations fail
     * @throws RuntimeFailure if ownership or secret-source checks fail
     */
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

    /**
     * Filters severity, routes the owner, rotates as required, redacts/truncates content and
     * appends one complete encoded event under the writer monitor.
     *
     * @param event the validated producer event; owners absent from the registry route to
     *     unclassified
     * @throws IOException if segment/metadata I/O fails
     * @throws RuntimeFailure if quota, ownership or event-header headroom prevents a safe write
     */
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

    /**
     * Redacts configured secret values and credential-like assignments, then bounds UTF-8 event
     * bytes while preserving header fields and avoiding a trailing high surrogate at the truncation
     * cut.
     */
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

    /**
     * Counts owned data plus metadata bytes and file count, then evicts only eligible closed
     * segments until both stream and global budgets can admit the pending append. Stop policy or no
     * eligible victim is a failure.
     */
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

    /**
     * Scans recognized .log.meta pairs without following symlinks, ignores other owners and rejects
     * malformed owned metadata before retention decisions.
     */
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

    /**
     * Formats ownership, stream, end instant, run and sequence for a newly published segment
     * sidecar; no credential values are included.
     */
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

    /**
     * Updates the active segment's end metadata and removes it from the active set; it becomes
     * eligible for later retention.
     */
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

    /**
     * Derives a segment's sibling metadata path by appending .meta; it does not create the sidecar.
     */
    private static Path meta(Path path) {
        return path.resolveSibling(path.getFileName() + ".meta");
    }

    /** Maps INFO, WARN and ERROR to their filter ordering; source/tag category is independent. */
    private static int rank(String level) {
        return switch (level) {
            case "WARN" -> 1;
            case "ERROR" -> 2;
            default -> 0;
        };
    }

    /**
     * Computes floor(size * percentage / 100) without first multiplying the full size.
     *
     * @param size the nonnegative byte budget
     * @param percentage the validated retention percentage, from 1 through 95
     * @return the byte boundary at which rotation/retention begins
     */
    public static long threshold(long size, long percentage) {
        return size / 100 * percentage + (size % 100) * percentage / 100;
    }

    /**
     * Finalizes active metadata and releases the ownership lock/channel even when finalization
     * fails.
     *
     * @throws IOException if metadata finalization or resource release fails
     */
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
