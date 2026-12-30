package els.inuz.tools.runtime.process;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;
import els.inuz.tools.runtime.logging.LogEvent;
import els.inuz.tools.runtime.logging.LogTransport;

import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Owned native application/collector lifecycle with external PostgreSQL readiness checks.
 *
 * <p>The CLI supplies this driver after selecting one protected settings file. Use {@code ./inuz
 * start --app --wait}, {@code ./inuz ps --all} and {@code ./inuz stop --app}; only verified process
 * records may be signalled. Docker and managed database selection are rejected, not silently
 * replaced. The application runs from a digest-checked JAR copy so a rebuild cannot alter an
 * already running JVM's artifact. This driver does not create, stop or delete the external
 * database.
 */
public final class NativeDriver {
    /** The absolute repository/distribution root containing the Wrapper and source launcher. */
    private final Path root;

    /** The validated selected configuration snapshot used by every lifecycle phase. */
    private final Settings settings;

    /**
     * Selects the native implementation and rejects modes it cannot safely provide.
     *
     * @param root the repository/distribution root
     * @param settings the immutable selected settings
     * @throws RuntimeFailure if Docker or a managed database is requested
     */
    public NativeDriver(Path root, Settings settings) {
        this.root = root;
        this.settings = settings;
        if (settings.bool("INUZ_DOCKER_ENABLED"))
            throw new RuntimeFailure("INUZ-DOCKER-E0001", 3, "");
        if (ServiceDescriptor.selected(settings).stream()
                .anyMatch(s -> s.id().equals("db") && s.managed())) unsupported();
    }

    /**
     * Checks JDK version, application credentials, protected key files and optional
     * artifact/certificate presence without connecting to PostgreSQL or validating key contents.
     *
     * @param artifact whether an existing application JAR is required
     * @throws RuntimeFailure if a prerequisite is absent, unsafe or unsupported
     */
    public void startupResources(boolean artifact) {
        if (Runtime.version().feature() != 21) throw new RuntimeFailure("INUZ-GRADLE-E0002", 3, "");
        settings.password("INUZ_DB");
        if (settings.bool("INUZ_DB_MIGRATE_ON_START")) unsupported();
        for (String key : List.of("INUZ_JWT_PRIVATE_KEY_FILE", "INUZ_JWT_PUBLIC_KEY_FILE")) {
            if (settings.get(key).isEmpty()) throw RuntimeFailure.settings("E0004", key);
            try {
                PrivateFiles.secret(settings.path(key));
            } catch (IOException ex) {
                throw RuntimeFailure.settings("E0008", key);
            }
        }
        if (artifact && !Files.isRegularFile(settings.path("INUZ_APP_JAR")))
            throw new RuntimeFailure("INUZ-GRADLE-E0005", 3, "INUZ_APP_JAR");
        if (!settings.get("INUZ_DB_SSL_ROOT_CERT").isEmpty()
                && !Files.isRegularFile(settings.path("INUZ_DB_SSL_ROOT_CERT")))
            throw RuntimeFailure.settings("E0008", "INUZ_DB_SSL_ROOT_CERT");
    }

    /**
     * Attempts server-style binds to enabled API/management addresses, rejecting live listeners but
     * allowing a closed connection's TIME_WAIT state.
     *
     * @throws RuntimeFailure if an enabled listener cannot bind
     */
    public void ports() {
        for (String key :
                settings.bool("INUZ_MANAGEMENT_SEPARATE_PORT")
                        ? List.of("INUZ_API_PORT", "INUZ_MANAGEMENT_PORT")
                        : List.of("INUZ_API_PORT")) {
            try (var socket = new java.net.ServerSocket()) {
                // Match the server bind semantics: closed connections in TIME_WAIT must not
                // prevent a restart, while a live TCP listener still makes bind fail.
                socket.setReuseAddress(true);
                socket.bind(
                        new InetSocketAddress(
                                settings.get("INUZ_APP_BIND_ADDRESS"), settings.integer(key)));
            } catch (IOException e) {
                throw new RuntimeFailure("INUZ-CLI-E0005", 3, key);
            }
        }
    }

    /**
     * Runs the selected project's bootJar task through the Wrapper; Gradle console output is
     * inherited rather than captured as internal dependency events.
     *
     * @param noCache whether to disable build-cache reuse and rerun tasks
     * @param dryRun whether to print the build plan without launching Gradle
     * @throws Exception if preflight, process launch or Gradle completion fails
     */
    public void build(boolean noCache, boolean dryRun) throws Exception {
        Path wrapper = root.resolve("gradlew");
        if (!Files.isExecutable(wrapper)) throw new RuntimeFailure("INUZ-GRADLE-E0001", 3, "");
        Path project =
                root.resolve(settings.get("INUZ_APP_GRADLE_PROJECT").substring(1).replace(':', '/'))
                        .normalize();
        if (!project.startsWith(root) || !Files.isRegularFile(project.resolve("build.gradle.kts")))
            throw RuntimeFailure.settings("E0003", "INUZ_APP_GRADLE_PROJECT");
        if (dryRun) {
            System.out.println(
                    "PLAN build " + settings.get("INUZ_APP_GRADLE_PROJECT") + ":bootJar");
            return;
        }
        settings.unchanged();
        List<String> command =
                new ArrayList<>(
                        List.of(
                                wrapper.toString(),
                                settings.get("INUZ_APP_GRADLE_PROJECT") + ":bootJar",
                                "--console=plain"));
        if (noCache) command.addAll(List.of("--no-build-cache", "--rerun-tasks"));
        Process process = new ProcessBuilder(command).directory(root.toFile()).inheritIO().start();
        if (process.waitFor() != 0) throw new RuntimeFailure("INUZ-GRADLE-E0003", 1, "");
        if (!Files.isRegularFile(settings.path("INUZ_APP_JAR")))
            throw new RuntimeFailure("INUZ-GRADLE-E0005", 3, "INUZ_APP_JAR");
    }

    /**
     * Serializes lifecycle changes, verifies/reuses an owned process or starts a private JAR copy
     * after preparing the collector.
     *
     * @param wait whether to wait for nonce-bound readiness, not only process creation
     * @param dryRun whether to print a plan without creating runtime state
     * @throws Exception if prerequisites, ownership, collector startup or application readiness
     *     fail
     */
    public void start(boolean wait, boolean dryRun) throws Exception {
        startupResources(true);
        if (dryRun) {
            System.out.println(
                    "PLAN start app; verify external db through readiness; prepare local"
                            + " collector");
            return;
        }
        withLock(
                () -> {
                    noActiveOperation();
                    var existing = state("app");
                    if (existing.isPresent() && existing.get().verified().isPresent()) {
                        if (wait) awaitReady(existing.get());
                        return;
                    }
                    ports();
                    settings.unchanged();
                    ensureCollector();
                    String identity = "-Dinuz.instanceId=" + UUID.randomUUID();
                    Path snapshot = snapshot(identity);
                    if (existing.isPresent())
                        Files.deleteIfExists(snapshot(existing.get().commandIdentity()));
                    PrivateFiles.noLinks(snapshot);
                    String digest = ProcessState.digest(settings.path("INUZ_APP_JAR"));
                    Files.copy(settings.path("INUZ_APP_JAR"), snapshot);
                    Files.setPosixFilePermissions(
                            snapshot,
                            java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
                    if (!ProcessState.digest(snapshot).equals(digest)) {
                        Files.deleteIfExists(snapshot);
                        throw new RuntimeFailure("INUZ-GRADLE-E0005", 3, "INUZ_APP_JAR");
                    }
                    Process app =
                            new ProcessBuilder(
                                            java(),
                                            "-Dinuz.projectRoot=" + root,
                                            "-Dinuz.settingsDigest=" + settings.contentDigest(),
                                            identity,
                                            "-jar",
                                            snapshot.toString(),
                                            "--settings",
                                            settings.file().toString())
                                    .directory(root.toFile())
                                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                                    .start();
                    ProcessState owned =
                            ProcessState.of(app, settings, identity).withArtifact(snapshot);
                    owned.save(statePath("app"));
                    try {
                        LogTransport.send(
                                settings,
                                LogEvent.create(
                                        "cli",
                                        "tools.cli",
                                        "INFO",
                                        "",
                                        "Application process started."));
                        if (wait) awaitReady(owned);
                    } catch (Exception e) {
                        stopProcess(owned, settings.integer("INUZ_STOP_TIMEOUT_SECONDS"));
                        throw e;
                    }
                });
    }

    /**
     * Stops only verified owned application/collector processes with graceful per-process
     * deadlines; down cleanup happens after successful stops and preserves user data/settings/logs.
     *
     * @param timeout the graceful wait in seconds for each managed process
     * @param down whether to remove process records and the stopped application snapshot
     * @param dryRun whether to print the stop plan without sending signals
     * @throws Exception if another operation is active, identity is unsafe or graceful stop does
     *     not finish
     */
    public void stop(int timeout, boolean dryRun, boolean down) throws Exception {
        if (dryRun) {
            state("app").ifPresent(ProcessState::verified);
            System.out.println(
                    "PLAN stop owned app and collector; preserve data, settings, logs and backups");
            return;
        }
        withLock(
                () -> {
                    noActiveOperation();
                    settings.unchanged();
                    var app = state("app");
                    if (app.isPresent()) stopProcess(app.get(), timeout);
                    var collector = state("collector");
                    if (collector.isPresent()) stopProcess(collector.get(), timeout);
                    if (down) {
                        if (app.isPresent())
                            Files.deleteIfExists(snapshot(app.get().commandIdentity()));
                        Files.deleteIfExists(statePath("app"));
                        Files.deleteIfExists(statePath("collector"));
                    }
                });
    }

    /**
     * Runs a validated offline operation from a checked JAR copy, recording its process identity
     * while it is active. Writes require the owned application to be stopped.
     *
     * @param operation status, info, migrate or identity-bootstrap
     * @param options validated CLI options; identity bootstrap requires username, tenant and
     *     password-file
     * @param dryRun whether to print the operation plan without creating a process or runtime state
     * @throws Exception if credentials, ownership, snapshot copying, timeout or child execution
     *     fail
     */
    public void database(String operation, Map<String, String> options, boolean dryRun)
            throws Exception {
        if (!Files.isRegularFile(settings.path("INUZ_APP_JAR")))
            throw new RuntimeFailure("INUZ-GRADLE-E0005", 3, "INUZ_APP_JAR");
        boolean write = operation.equals("migrate") || operation.equals("identity-bootstrap");
        settings.password(write ? "INUZ_DB_MIGRATION" : "INUZ_DB");
        if (dryRun) {
            System.out.println(
                    "PLAN offline database operation "
                            + operation
                            + "; preserve data and settings");
            return;
        }
        withLock(
                () -> {
                    noActiveOperation();
                    if (write && state("app").flatMap(ProcessState::verified).isPresent())
                        throw new RuntimeFailure("INUZ-CLI-E0011", 5, "");
                    settings.unchanged();
                    boolean existingCollector =
                            state("collector").flatMap(ProcessState::verified).isPresent();
                    ensureCollector();
                    Path copy =
                            settings.path("INUZ_RUNTIME_DIR")
                                    .resolve("operation-" + UUID.randomUUID() + ".jar");
                    String expectedDigest = ProcessState.digest(settings.path("INUZ_APP_JAR"));
                    PrivateFiles.noLinks(copy);
                    Files.copy(settings.path("INUZ_APP_JAR"), copy);
                    Files.setPosixFilePermissions(
                            copy,
                            java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
                    if (!ProcessState.digest(copy).equals(expectedDigest)) {
                        Files.deleteIfExists(copy);
                        throw new RuntimeFailure("INUZ-GRADLE-E0005", 3, "INUZ_APP_JAR");
                    }
                    String identity = "-Dinuz.operationId=" + UUID.randomUUID();
                    List<String> args =
                            new ArrayList<>(
                                    List.of(
                                            java(),
                                            identity,
                                            "-Dinuz.projectRoot=" + root,
                                            "-Dinuz.settingsDigest=" + settings.contentDigest(),
                                            "-jar",
                                            copy.toString(),
                                            "--settings",
                                            settings.file().toString(),
                                            "--operation",
                                            operation));
                    if (operation.equals("identity-bootstrap"))
                        for (String key : List.of("--username", "--password-file", "--tenant")) {
                            args.add(key);
                            args.add(
                                    key.equals("--password-file")
                                            ? Path.of(options.get(key))
                                                    .toAbsolutePath()
                                                    .normalize()
                                                    .toString()
                                            : options.get(key));
                        }
                    Process process = null;
                    try {
                        process =
                                new ProcessBuilder(args)
                                        .directory(root.toFile())
                                        .inheritIO()
                                        .start();
                        ProcessState.of(process, settings, identity)
                                .withArtifact(copy)
                                .save(statePath("operation"));
                        if (!process.waitFor(
                                settings.integer("INUZ_START_TIMEOUT_SECONDS"), TimeUnit.SECONDS)) {
                            process.destroy();
                            if (!process.waitFor(
                                    settings.integer("INUZ_STOP_TIMEOUT_SECONDS"),
                                    TimeUnit.SECONDS))
                                throw new RuntimeFailure("INUZ-CLI-E0007", 4, "");
                            throw new RuntimeFailure("INUZ-CLI-E0010", 6, "");
                        }
                        boolean success = process.exitValue() == 0;
                        LogTransport.send(
                                settings,
                                LogEvent.create(
                                        "cli",
                                        "tools.cli",
                                        success ? "INFO" : "ERROR",
                                        success ? "" : "INUZ-CLI-E0010",
                                        "Offline database operation "
                                                + operation
                                                + (success ? " completed." : " failed.")));
                        if (!success)
                            throw new RuntimeFailure(
                                    operation.equals("identity-bootstrap")
                                            ? "INUZ-CLI-E0012"
                                            : "INUZ-CLI-E0010",
                                    operation.equals("identity-bootstrap") ? 1 : 6,
                                    "");
                    } finally {
                        if (process == null || !process.isAlive()) {
                            Files.deleteIfExists(copy);
                            Files.deleteIfExists(statePath("operation"));
                            if (!existingCollector) {
                                var collector = state("collector");
                                if (collector.isPresent())
                                    stopProcess(
                                            collector.get(),
                                            settings.integer("INUZ_STOP_TIMEOUT_SECONDS"));
                            }
                        }
                    }
                });
    }

    /**
     * Polls the exact application instance until its configured readiness phase deadline; an exited
     * process or an expired deadline is not successful startup.
     */
    private void awaitReady(ProcessState process) throws Exception {
        long deadline =
                System.nanoTime()
                        + TimeUnit.SECONDS.toNanos(settings.number("INUZ_START_TIMEOUT_SECONDS"));
        while (System.nanoTime() < deadline) {
            if (process.verified().isEmpty()) throw new RuntimeFailure("INUZ-CLI-E0006", 4, "");
            if (ready(process)) return;
            Thread.sleep(200);
        }
        throw new RuntimeFailure("INUZ-CLI-E0006", 4, "");
    }

    /**
     * Checks readiness only for a live verified application state record.
     *
     * @return true only when that owned process responds ready with its nonce
     * @throws Exception if state or ownership cannot be safely inspected
     */
    public boolean health() throws Exception {
        var app = state("app");
        return app.isPresent() && app.get().verified().isPresent() && ready(app.get());
    }

    /**
     * Uses the enabled API/management readiness URL with a one-second HTTP deadline and requires
     * both HTTP 200 and the recorded X-Inuz-Instance nonce; failures return false.
     */
    private boolean ready(ProcessState process) {
        int port =
                settings.integer(
                        settings.bool("INUZ_MANAGEMENT_SEPARATE_PORT")
                                ? "INUZ_MANAGEMENT_PORT"
                                : "INUZ_API_PORT");
        String host = settings.get("INUZ_APP_BIND_ADDRESS");
        if (host.equals("0.0.0.0")) host = "127.0.0.1";
        if (host.equals("::")) host = "::1";
        try {
            URI uri = new URI("http", null, host, port, "/actuator/health/readiness", null, null);
            HttpRequest request =
                    HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(1)).GET().build();
            var response =
                    HttpClient.newBuilder()
                            .connectTimeout(Duration.ofSeconds(1))
                            .followRedirects(HttpClient.Redirect.NEVER)
                            .build()
                            .send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() == 200
                    && response.headers()
                            .firstValue("X-Inuz-Instance")
                            .filter(
                                    process.commandIdentity()
                                                    .substring("-Dinuz.instanceId=".length())
                                            ::equals)
                            .isPresent();
        } catch (IOException | InterruptedException | URISyntaxException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Classifies the verified application without treating a live PID as sufficient readiness.
     *
     * @return STOPPED, RUNNING_NOT_READY or READY
     * @throws Exception if state identity is unsafe or cannot be read
     */
    public String status() throws Exception {
        var app = state("app");
        if (app.isEmpty() || app.get().verified().isEmpty()) return "STOPPED";
        return ready(app.get()) ? "READY" : "RUNNING_NOT_READY";
    }

    /**
     * Verifies an existing owned collector or starts the JDK source collector and waits for an
     * acknowledged write. Stdout/stderr of that managed collector are not raw user-facing logs.
     *
     * @throws Exception if collector ownership, launch, state recording or acknowledged startup
     *     fails
     */
    public void ensureCollector() throws Exception {
        PrivateFiles.directory(settings.path("INUZ_RUNTIME_DIR"));
        var previous = state("collector");
        if (previous.isPresent() && previous.get().verified().isPresent()) {
            LogTransport.sendRequired(
                    settings,
                    LogEvent.create(
                            "logging",
                            "tools.logging",
                            "INFO",
                            "",
                            "Collector availability checked."));
            return;
        }
        Process process =
                new ProcessBuilder(
                                java(),
                                "-Dinuz.settingsDigest=" + settings.contentDigest(),
                                "--source",
                                "21",
                                root.resolve("tools/launcher/Launch.java").toString(),
                                root.toString(),
                                "__collector",
                                settings.file().toString())
                        .directory(root.toFile())
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
        ProcessState record = ProcessState.of(process, settings, settings.file().toString());
        record.save(statePath("collector"));
        long deadline =
                System.nanoTime()
                        + TimeUnit.SECONDS.toNanos(settings.number("INUZ_START_TIMEOUT_SECONDS"));
        while (process.isAlive() && System.nanoTime() < deadline) {
            try {
                LogTransport.sendRequired(
                        settings,
                        LogEvent.create(
                                "logging", "tools.logging", "INFO", "", "Collector initialized."));
                return;
            } catch (RuntimeFailure e) {
                Thread.sleep(100);
            }
        }
        if (process.isAlive()) process.destroy();
        throw new RuntimeFailure("INUZ-LOGGING-E0006", 3, "");
    }

    /**
     * Refuses lifecycle changes when a verified offline data-operation process is still running; an
     * unverifiable live PID is not ignored.
     */
    private void noActiveOperation() throws IOException {
        if (state("operation").flatMap(ProcessState::verified).isPresent())
            throw new RuntimeFailure("INUZ-CLI-E0013", 5, "operation");
    }

    /**
     * Derives the owned application JAR-copy path only from a well-formed instance identity
     * argument.
     */
    private Path snapshot(String identity) {
        String prefix = "-Dinuz.instanceId=";
        if (!identity.startsWith(prefix)
                || !identity.substring(prefix.length()).matches("[a-f0-9-]{36}"))
            throw new RuntimeFailure("INUZ-CLI-E0004", 5, "");
        return settings.path("INUZ_RUNTIME_DIR")
                .resolve("application-" + identity.substring(prefix.length()) + ".jar");
    }

    /** Loads one service record under the selected runtime directory and project ownership. */
    private Optional<ProcessState> state(String service) throws IOException {
        return ProcessState.read(statePath(service), settings);
    }

    /**
     * Builds the internal service.process path; callers supply a controlled service identifier, not
     * arbitrary user input.
     */
    private Path statePath(String service) {
        return settings.path("INUZ_RUNTIME_DIR").resolve(service + ".process");
    }

    /**
     * Uses the java executable from the current JVM's java.home rather than whichever binary a
     * changed PATH might find.
     */
    private static String java() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    /**
     * Verifies identity immediately before graceful termination and waits without force-killing or
     * signalling a recycled PID.
     */
    private static void stopProcess(ProcessState state, int timeout) throws Exception {
        var process = state.verified();
        if (process.isEmpty()) return;
        process.get().destroy();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeout);
        while (state.verified().isPresent()) {
            if (System.nanoTime() >= deadline) throw new RuntimeFailure("INUZ-CLI-E0007", 4, "");
            Thread.sleep(100);
        }
    }

    /**
     * Prepares the private runtime directory and holds an exclusive lifecycle file lock for the
     * entire action, including its child wait.
     */
    private void withLock(Work work) throws Exception {
        PrivateFiles.directory(settings.path("INUZ_RUNTIME_DIR"));
        Path file = settings.path("INUZ_RUNTIME_DIR").resolve("lifecycle.lock");
        PrivateFiles.noLinks(file);
        try (var channel =
                        FileChannel.open(
                                file,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.WRITE,
                                LinkOption.NOFOLLOW_LINKS);
                var lock = channel.tryLock()) {
            if (lock == null) throw new RuntimeFailure("INUZ-CLI-E0004", 5, "");
            work.run();
        } catch (OverlappingFileLockException e) {
            throw new RuntimeFailure("INUZ-CLI-E0004", 5, "");
        }
    }

    /** One lifecycle action executed while the driver owns its exclusive runtime lock. */
    @FunctionalInterface
    private interface Work {
        /**
         * Performs the action without swallowing failures or losing the lifecycle lock.
         *
         * @throws Exception when the lifecycle action cannot complete safely
         */
        void run() throws Exception;
    }

    /**
     * Throws the explicit unsupported-operation diagnostic; no fallback driver or destructive
     * substitute is selected.
     */
    private static void unsupported() {
        throw new RuntimeFailure("INUZ-CLI-E0003", 3, "");
    }
}
