package els.inuz.tools.runtime.logging;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/**
 * Bounded local socket protocol with peer checks and acknowledgements after collector writes.
 *
 * <p>Producers call sendRequired when persistence is mandatory, or send when explicit stderr
 * fallback is allowed. The writer owns redaction; fallback prints only safe header metadata, never
 * arbitrary producer text. Retrying must retain the same event ID. Field serialization uses
 * DataOutputStream writeUTF bounds as well as a bounded frame; an oversized producer field may fail
 * before the writer can truncate it. Acknowledgement does not promise survival of a power failure.
 */
public final class LogTransport {
    /** Prevents construction of this static local-transport utility. */
    private LogTransport() {}

    /**
     * Selects the collector socket beside managed process state.
     *
     * @param settings the selected runtime directory configuration
     * @return the logs.sock path without opening it
     */
    public static Path socket(Settings settings) {
        return settings.path("INUZ_RUNTIME_DIR").resolve("logs.sock");
    }

    /**
     * Attempts acknowledged delivery and applies only the explicitly selected stderr fallback
     * policy.
     *
     * @param settings the selected transport and failure policy
     * @param event the producer event to send; retain its ID across retries
     * @return true after acknowledged persistence, false after permitted stderr fallback
     * @throws RuntimeFailure if mandatory delivery fails under stop policy
     */
    public static boolean send(Settings settings, LogEvent event) {
        try {
            sendRequired(settings, event);
            return true;
        } catch (RuntimeFailure failure) {
            if (!settings.get("INUZ_LOG_FAILURE_ACTION").equals("stderr")) throw failure;
            System.err.println(
                    "[LOGGING-WARN] INUZ-LOGGING-W0004 File logging fell back to stderr.");
            // Do not echo arbitrary producer text when the collector cannot apply redaction.
            System.err.println(
                    event.tag()
                            + " "
                            + event.code()
                            + " package="
                            + event.owner()
                            + " eventId="
                            + event.id());
            return false;
        }
    }

    /**
     * Connects to the local collector, writes one bounded frame and requires an OK acknowledgement
     * before the deadline.
     *
     * @param settings the selected socket and acknowledgement-timeout settings
     * @param event the non-null event whose serialized fields must fit writeUTF/frame limits
     * @throws RuntimeFailure if connection, frame, collector or acknowledgement checks fail
     */
    public static void sendRequired(Settings settings, LogEvent event) {
        long deadline =
                System.nanoTime() + settings.number("INUZ_LOG_WRITE_TIMEOUT_MILLIS") * 1_000_000;
        try {
            PrivateFiles.noLinks(socket(settings));
            try (var channel = SocketChannel.open(StandardProtocolFamily.UNIX)) {
                channel.configureBlocking(false);
                channel.connect(UnixDomainSocketAddress.of(socket(settings)));
                while (!channel.finishConnect())
                    waitFor(channel, SelectionKey.OP_CONNECT, deadline);
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (var out = new DataOutputStream(bytes)) {
                    out.writeUTF(event.id());
                    out.writeUTF(event.timestamp().toString());
                    out.writeUTF(event.source());
                    out.writeUTF(event.owner());
                    out.writeUTF(event.severity());
                    out.writeUTF(event.code());
                    out.writeUTF(event.message());
                }
                if (bytes.size() > settings.number("INUZ_LOG_MAX_EVENT_BYTES") * 4)
                    throw new RuntimeFailure("INUZ-LOGGING-E0003", 3, "");
                frame(channel, bytes.toByteArray(), deadline);
                String response =
                        new String(
                                readFrame(channel, 256, deadline),
                                java.nio.charset.StandardCharsets.UTF_8);
                if (!response.equals("OK")) {
                    if (!ResourceBundle.getBundle("els.inuz.tools.runtime.messages")
                            .containsKey(response)) response = "INUZ-LOGGING-E0006";
                    throw new RuntimeFailure(response, 3, "");
                }
            }
        } catch (java.net.SocketTimeoutException e) {
            throw new RuntimeFailure("INUZ-LOGGING-E0007", 3, "");
        } catch (IOException | IllegalArgumentException e) {
            throw new RuntimeFailure("INUZ-LOGGING-E0006", 3, "");
        }
    }

    /**
     * Writes a four-byte length followed by exactly the supplied bytes using the shared absolute
     * monotonic deadline.
     */
    static void frame(SocketChannel channel, byte[] bytes, long deadline) throws IOException {
        ByteBuffer length = ByteBuffer.allocate(4).putInt(bytes.length);
        length.flip();
        transfer(channel, length, true, deadline);
        transfer(channel, ByteBuffer.wrap(bytes), true, deadline);
    }

    /** Reads and validates a positive bounded frame length before allocating its payload buffer. */
    static byte[] readFrame(SocketChannel channel, int maximum, long deadline) throws IOException {
        ByteBuffer length = ByteBuffer.allocate(4);
        transfer(channel, length, false, deadline);
        length.flip();
        int size = length.getInt();
        if (size < 1 || size > maximum) throw new IOException("Frame size refused");
        ByteBuffer data = ByteBuffer.allocate(size);
        transfer(channel, data, false, deadline);
        return data.array();
    }

    /**
     * Completes one nonblocking read or write without extending the original deadline; peer closure
     * and timeout are failures.
     */
    private static void transfer(
            SocketChannel channel, ByteBuffer bytes, boolean write, long deadline)
            throws IOException {
        while (bytes.hasRemaining()) {
            int count = write ? channel.write(bytes) : channel.read(bytes);
            if (count < 0) throw new EOFException();
            if (count == 0)
                waitFor(channel, write ? SelectionKey.OP_WRITE : SelectionKey.OP_READ, deadline);
        }
    }

    /**
     * Waits for the requested channel readiness operation only until the original monotonic
     * deadline.
     */
    private static void waitFor(SocketChannel channel, int operation, long deadline)
            throws IOException {
        long remaining = deadline - System.nanoTime();
        if (remaining <= 0) throw new SocketTimeoutException();
        try (var selector = Selector.open()) {
            channel.register(selector, operation);
            if (selector.select(Math.max(1, remaining / 1_000_000)) == 0
                    && System.nanoTime() >= deadline) throw new SocketTimeoutException();
        }
    }

    /**
     * Owns the private socket and one writer, verifies peers, handles bounded event frames and
     * acknowledges only completed writes. It keeps at most 4,096 recent event IDs for five minutes.
     *
     * @param settings the validated collector configuration; only the managed collector process
     *     should call this
     * @throws IOException if socket, framing or writer resources cannot be used
     */
    public static void collect(Settings settings) throws IOException {
        PrivateFiles.directory(settings.path("INUZ_RUNTIME_DIR"));
        Path socket = socket(settings);
        PrivateFiles.noLinks(socket);
        // A verified owner holds this lock before removing an obsolete socket path.
        Path lockPath = settings.path("INUZ_RUNTIME_DIR").resolve("collector.lock");
        PrivateFiles.noLinks(lockPath);
        try (var channel =
                        FileChannel.open(
                                lockPath,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.WRITE,
                                LinkOption.NOFOLLOW_LINKS);
                var lock = channel.tryLock()) {
            if (lock == null) throw new RuntimeFailure("INUZ-LOGGING-E0005", 5, "");
            if (Files.exists(socket, LinkOption.NOFOLLOW_LINKS)
                    && !Files.readAttributes(
                                    socket,
                                    java.nio.file.attribute.BasicFileAttributes.class,
                                    LinkOption.NOFOLLOW_LINKS)
                            .isOther()) throw new RuntimeFailure("INUZ-LOGGING-E0005", 5, "");
            Files.deleteIfExists(socket);
            try (var writer = new LogWriter(settings);
                    var server = ServerSocketChannel.open(StandardProtocolFamily.UNIX)) {
                server.bind(UnixDomainSocketAddress.of(socket));
                Files.setPosixFilePermissions(
                        socket,
                        java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
                LinkedHashMap<String, Long> received = new LinkedHashMap<>();
                while (!Thread.currentThread().isInterrupted()) {
                    try (var client = server.accept()) {
                        client.configureBlocking(false);
                        long deadline =
                                System.nanoTime()
                                        + settings.number("INUZ_LOG_WRITE_TIMEOUT_MILLIS")
                                                * 1_000_000;
                        String response = "OK";
                        try {
                            var peer = client.getOption(jdk.net.ExtendedSocketOptions.SO_PEERCRED);
                            if (!peer.user().equals(Files.getOwner(socket)))
                                throw new IOException("Peer ownership refused");
                            byte[] data =
                                    readFrame(
                                            client,
                                            Math.toIntExact(
                                                    settings.number("INUZ_LOG_MAX_EVENT_BYTES")
                                                            * 4),
                                            deadline);
                            LogEvent event;
                            try (var input = new DataInputStream(new ByteArrayInputStream(data))) {
                                event =
                                        new LogEvent(
                                                input.readUTF(),
                                                Instant.parse(input.readUTF()),
                                                input.readUTF(),
                                                input.readUTF(),
                                                input.readUTF(),
                                                input.readUTF(),
                                                input.readUTF());
                                if (input.available() != 0)
                                    throw new IOException("Trailing frame data");
                            }
                            long now = System.nanoTime();
                            received.entrySet()
                                    .removeIf(e -> now - e.getValue() > 300_000_000_000L);
                            if (!received.containsKey(event.id())) {
                                writer.write(event);
                                received.put(event.id(), now);
                                if (received.size() > 4096)
                                    received.remove(received.keySet().iterator().next());
                            }
                        } catch (RuntimeFailure e) {
                            response = e.code();
                        } catch (IOException | IllegalArgumentException e) {
                            response = "INUZ-LOGGING-E0006";
                        }
                        frame(
                                client,
                                response.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                                deadline);
                    } catch (IOException e) {
                        System.err.println(
                                "[LOGGING-ERR] INUZ-LOGGING-E0006 Collector connection failed.");
                    }
                }
            } finally {
                Files.deleteIfExists(socket);
            }
        }
    }
}
