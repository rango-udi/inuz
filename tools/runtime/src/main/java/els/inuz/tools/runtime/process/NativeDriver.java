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
 * Native process lifecycle. External PostgreSQL is checked through application readiness, never
 * managed.
 */
public final class NativeDriver {
    private final Path root;
    private final Settings settings;

    public NativeDriver(Path root, Settings settings) {
        this.root = root;
        this.settings = settings;
        if (settings.bool("INUZ_DOCKER_ENABLED"))
            throw new RuntimeFailure("INUZ-DOCKER-E0001", 3, "");
        if (ServiceDescriptor.selected(settings).stream()
                .anyMatch(s -> s.id().equals("db") && s.managed())) unsupported();
    }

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

    public boolean health() throws Exception {
        var app = state("app");
        return app.isPresent() && app.get().verified().isPresent() && ready(app.get());
    }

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

    public String status() throws Exception {
        var app = state("app");
        if (app.isEmpty() || app.get().verified().isEmpty()) return "STOPPED";
        return ready(app.get()) ? "READY" : "RUNNING_NOT_READY";
    }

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

    private void noActiveOperation() throws IOException {
        if (state("operation").flatMap(ProcessState::verified).isPresent())
            throw new RuntimeFailure("INUZ-CLI-E0013", 5, "operation");
    }

    private Path snapshot(String identity) {
        String prefix = "-Dinuz.instanceId=";
        if (!identity.startsWith(prefix)
                || !identity.substring(prefix.length()).matches("[a-f0-9-]{36}"))
            throw new RuntimeFailure("INUZ-CLI-E0004", 5, "");
        return settings.path("INUZ_RUNTIME_DIR")
                .resolve("application-" + identity.substring(prefix.length()) + ".jar");
    }

    private Optional<ProcessState> state(String service) throws IOException {
        return ProcessState.read(statePath(service), settings);
    }

    private Path statePath(String service) {
        return settings.path("INUZ_RUNTIME_DIR").resolve(service + ".process");
    }

    private static String java() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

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

    @FunctionalInterface
    private interface Work {
        void run() throws Exception;
    }

    private static void unsupported() {
        throw new RuntimeFailure("INUZ-CLI-E0003", 3, "");
    }
}
