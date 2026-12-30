package els.inuz.tools.runtime;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;
import els.inuz.tools.runtime.logging.LogEvent;
import els.inuz.tools.runtime.logging.LogTransport;
import els.inuz.tools.runtime.process.NativeDriver;
import els.inuz.tools.runtime.process.ProcessState;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * JDK-only command entry point for settings, native lifecycle and observation operations.
 *
 * <p>From the repository root, {@code ./inuz help --database} explains supported administration
 * commands without settings, and {@code ./inuz bootstrap --env --dry-run} previews configuration
 * creation. The launcher passes the root as the first internal argument. User-facing diagnostics
 * print registered codes and safe context, never raw exception stacks or secret setting values.
 */
public final class InuzCli {
    /**
     * The accepted top-level commands; recognized but unimplemented operations still fail
     * explicitly.
     */
    private static final Set<String> KNOWN =
            Set.of(
                    "help",
                    "manual",
                    "version",
                    "docs",
                    "env",
                    "config",
                    "validate",
                    "bootstrap",
                    "rebuild",
                    "start",
                    "stop",
                    "down",
                    "restart",
                    "status",
                    "health",
                    "ps",
                    "logs",
                    "db",
                    "iam",
                    "backup",
                    "restore",
                    "update",
                    "clean",
                    "destroy");

    /** Prevents construction of the static command dispatcher. */
    private InuzCli() {}

    /**
     * Dispatches one invocation and maps expected failures or cancellation into stable shell exit
     * categories.
     *
     * @param args the source launcher's root argument followed by user CLI arguments
     */
    public static void main(String[] args) {
        int result;
        try {
            result = execute(args, System.getenv());
        } catch (RuntimeFailure e) {
            String source =
                    e.code().contains("SETTINGS")
                            ? "SETTINGS"
                            : e.code().contains("LOGGING")
                                    ? "LOGGING"
                                    : e.code().contains("DOCKER")
                                            ? "DOCKER"
                                            : e.code().contains("GRADLE") ? "GRADLE" : "CLI";
            System.err.println("[" + source + "-ERR] " + e.code() + " " + e.getMessage());
            result = e.exitCode();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println(
                    "[CLI-WARN] INUZ-CLI-W0002 Operation cancellation was requested. Inspect"
                            + " managed processes and confirm the result before retrying.");
            result = 5;
        } catch (Exception e) {
            System.err.println(
                    "[CLI-ERR] INUZ-CLI-E9999 Unexpected CLI failure. Review private runtime state"
                            + " and permissions.");
            result = 1;
        }
        if (result != 0) System.exit(result);
    }

    /**
     * Parses global settings/profile selection, handles read-only help/version paths, then
     * validates and dispatches a supported operation.
     *
     * @param args the root and command arguments, without shell evaluation
     * @param environment the environment snapshot considered under the selected file's override
     *     policy
     * @return the shell exit code; unsupported operations are not reported successful
     * @throws Exception if the command cannot be completed; main maps it to a safe diagnostic
     */
    static int execute(String[] args, Map<String, String> environment) throws Exception {
        if (args.length < 1) invalid();
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        List<String> input = new ArrayList<>(Arrays.asList(args).subList(1, args.length));
        Path file = root.resolve("inuz.settings"),
                template = root.resolve("inuz.settings.template");
        String profile = null;
        while (!input.isEmpty() && Set.of("--settings", "--profile").contains(input.getFirst())) {
            String option = input.removeFirst();
            if (input.isEmpty() || input.getFirst().startsWith("--")) invalid();
            String value = input.removeFirst();
            if (option.equals("--settings")) file = Path.of(value).toAbsolutePath().normalize();
            else profile = value;
        }
        String command = input.isEmpty() ? "help" : input.removeFirst();
        if (command.equals("__collector")) {
            if (input.size() != 1) invalid();
            Settings selected = Settings.load(Path.of(input.getFirst()), template, environment);
            String expectedDigest = System.getProperty("inuz.settingsDigest");
            if (expectedDigest != null && !expectedDigest.equals(selected.contentDigest()))
                throw new RuntimeFailure("INUZ-SETTINGS-E0007", 5, "");
            Thread main = Thread.currentThread();
            Runtime.getRuntime()
                    .addShutdownHook(
                            new Thread(
                                    () -> {
                                        main.interrupt();
                                        try {
                                            main.join(4000);
                                        } catch (InterruptedException e) {
                                            Thread.currentThread().interrupt();
                                        }
                                    }));
            LogTransport.collect(selected);
            return 0;
        }
        if (!KNOWN.contains(command)) throw new RuntimeFailure("INUZ-CLI-E0001", 2, "");
        if (command.equals("manual")) {
            if (input.size() != 1) invalid();
            if (!KNOWN.contains(input.getFirst()))
                throw new RuntimeFailure("INUZ-CLI-E0001", 2, "");
            String text = Files.readString(root.resolve("documents/operations/CLI_CONTRACT.md"));
            String marker = "### `" + input.getFirst() + "`";
            int begin = text.indexOf(marker);
            if (begin >= 0) {
                int end = text.indexOf("\n### ", begin + marker.length());
                int group = text.indexOf("\n## ", begin + marker.length());
                if (group >= 0 && (end < 0 || group < end)) end = group;
                System.out.println(text.substring(begin, end < 0 ? text.length() : end));
            } else help();
            return 0;
        }
        if (command.equals("help")) {
            if (input.size() > 1
                    || !input.isEmpty()
                            && !Set.of(
                                            "--all",
                                            "--lifecycle",
                                            "--database",
                                            "--monitoring",
                                            "--configuration")
                                    .contains(input.getFirst())) invalid();
            if (input.isEmpty() || input.getFirst().equals("--all")) help();
            else filteredHelp(input.getFirst());
            return 0;
        }
        if (input.equals(List.of("--help"))) {
            help();
            return 0;
        }
        if (command.equals("version")) {
            if (!input.isEmpty()) invalid();
            Properties version = new Properties();
            try (var reader = Files.newBufferedReader(root.resolve("version.properties"))) {
                version.load(reader);
            }
            System.out.println(
                    "Inuz CLI "
                            + version.getProperty("inuzVersion")
                            + "; settings schema=1; Java="
                            + Runtime.version()
                            + "; driver=native (Docker optional, adapter unavailable)");
            return 0;
        }
        if (command.equals("docs")) {
            docs(root, input);
            return 0;
        }
        Map<String, String> options = parse(command, input);
        String sub = options.getOrDefault("sub", "");
        boolean dry = options.containsKey("--dry-run");
        boolean generate =
                command.equals("bootstrap") || (command.equals("env") && sub.equals("generate"));
        if (generate) {
            if (options.containsKey("--docker"))
                throw new RuntimeFailure("INUZ-DOCKER-E0001", 3, "");
            boolean created = Settings.generate(file, template, dry);
            System.out.println(
                    dry
                            ? "PLAN create settings if absent; preserve existing settings"
                            : message(created ? "settings.created" : "settings.preserved"));
        }
        Settings settings =
                generate && dry && !Files.exists(file)
                        ? Settings.preview(file, template)
                        : Settings.load(file, template, environment);
        if (profile != null && !profile.equals(settings.get("INUZ_ENVIRONMENT")))
            throw RuntimeFailure.settings("E0003", "--profile/INUZ_ENVIRONMENT");
        for (String key : settings.ignoredEnvironment())
            System.err.println(
                    "[SETTINGS-WARN] INUZ-SETTINGS-W0001 Environment override was ignored. " + key);
        if (command.equals("env") || command.equals("config")) {
            if (sub.equals("generate") || sub.equals("check") || sub.equals("validate")) {
                if (command.equals("config") && sub.equals("check"))
                    new NativeDriver(root, settings).ports();
                System.out.println(message("settings.valid"));
                return 0;
            }
            settings.values().keySet().stream()
                    .filter(key -> !options.containsKey("--db") || key.startsWith("INUZ_DB_"))
                    .filter(key -> !options.containsKey("--app") || !key.startsWith("INUZ_DB_"))
                    .forEach(
                            key ->
                                    System.out.println(
                                            key
                                                    + "="
                                                    + (sub.equals("list")
                                                            ? (settings.get(key).isEmpty()
                                                                    ? "unset"
                                                                    : "set")
                                                            : settings.displayed(key))
                                                    + " ["
                                                    + settings.source(key)
                                                    + "]"));
            return 0;
        }
        if (command.equals("validate") && options.containsKey("--env")) {
            System.out.println(message("settings.valid"));
            return 0;
        }
        if (options.containsKey("--docker")) throw new RuntimeFailure("INUZ-DOCKER-E0001", 3, "");
        if (command.equals("bootstrap")
                && options.containsKey("--env")
                && !options.containsKey("--build")) return 0;
        NativeDriver driver = new NativeDriver(root, settings);
        switch (command) {
            case "validate" -> {
                driver.startupResources(true);
                driver.ports();
                System.out.println(
                        "Native startup resources are valid; database readiness is checked during"
                                + " start --wait.");
            }
            case "bootstrap" -> {
                if (!options.containsKey("--env")
                        || options.containsKey("--build")
                        || options.containsKey("--all")) driver.build(false, dry);
            }
            case "rebuild" -> driver.build(options.containsKey("--no-cache"), dry);
            case "start" -> {
                if (options.containsKey("--build")) driver.build(false, dry);
                driver.start(options.containsKey("--wait"), dry);
            }
            case "stop", "down" ->
                    driver.stop(
                            positive(
                                    options.getOrDefault(
                                            "--timeout",
                                            settings.get("INUZ_STOP_TIMEOUT_SECONDS"))),
                            dry,
                            command.equals("down"));
            case "restart" -> {
                driver.stop(settings.integer("INUZ_STOP_TIMEOUT_SECONDS"), dry, false);
                driver.start(options.containsKey("--wait"), dry);
            }
            case "status" ->
                    System.out.println("app=" + driver.status() + " db=EXTERNAL (not controlled)");
            case "health" -> {
                if (!driver.health()) throw new RuntimeFailure("INUZ-CLI-E0006", 4, "");
                System.out.println(
                        "app=healthy db=healthy (application readiness includes a database query)");
            }
            case "ps" -> processes(settings, options);
            case "logs" -> logs(settings, options);
            case "db" -> driver.database(sub, options, dry);
            case "iam" -> driver.database("identity-bootstrap", options, dry);
            default -> throw new RuntimeFailure("INUZ-CLI-E0003", 3, "");
        }
        return 0;
    }

    /**
     * Consumes the mutable argument list while validating command-specific options, required values
     * and scope combinations before any lifecycle mutation.
     */
    private static Map<String, String> parse(String command, List<String> input) {
        Map<String, Set<String>> allowed =
                Map.ofEntries(
                        Map.entry("env", Set.of("--app", "--db")),
                        Map.entry("config", Set.of()),
                        Map.entry("db", Set.of("--dry-run")),
                        Map.entry(
                                "iam",
                                Set.of("--username", "--password-file", "--tenant", "--dry-run")),
                        Map.entry("validate", Set.of("--env", "--all", "--docker")),
                        Map.entry(
                                "bootstrap",
                                Set.of(
                                        "--env",
                                        "--build",
                                        "--all",
                                        "--dry-run",
                                        "--docker",
                                        "--force")),
                        Map.entry("rebuild", Set.of("--app", "--no-cache", "--dry-run")),
                        Map.entry(
                                "start",
                                Set.of("--app", "--all", "--build", "--wait", "--dry-run")),
                        Map.entry("stop", Set.of("--app", "--all", "--timeout", "--dry-run")),
                        Map.entry("down", Set.of("--app", "--all", "--timeout", "--dry-run")),
                        Map.entry("restart", Set.of("--app", "--all", "--wait", "--dry-run")),
                        Map.entry("status", Set.of("--app", "--all", "--verbose")),
                        Map.entry("health", Set.of("--app", "--all")),
                        Map.entry("ps", Set.of("--all", "--running", "--stopped")),
                        Map.entry(
                                "logs",
                                Set.of("--app", "--all", "--tail", "--package", "--label")));
        if (!allowed.containsKey(command)) throw new RuntimeFailure("INUZ-CLI-E0003", 3, "");
        List<String> args = new ArrayList<>(input);
        Map<String, String> result = new LinkedHashMap<>();
        if (command.equals("env") || command.equals("config")) {
            if (args.isEmpty()) invalid();
            String sub = args.removeFirst();
            if (!(command.equals("env")
                            ? Set.of("generate", "list", "show", "check")
                            : Set.of("show", "validate", "check"))
                    .contains(sub)) invalid();
            result.put("sub", sub);
        }
        if (command.equals("db") || command.equals("iam")) {
            if (args.isEmpty()) invalid();
            String sub = args.removeFirst();
            if (!(command.equals("db") ? Set.of("status", "info", "migrate") : Set.of("bootstrap"))
                    .contains(sub)) throw new RuntimeFailure("INUZ-CLI-E0003", 3, "");
            result.put("sub", sub);
        }
        while (!args.isEmpty()) {
            String option = args.removeFirst();
            if (!allowed.get(command).contains(option) || result.containsKey(option)) invalid();
            String value = "true";
            if (Set.of(
                            "--timeout",
                            "--tail",
                            "--package",
                            "--label",
                            "--username",
                            "--password-file",
                            "--tenant")
                    .contains(option)) {
                if (args.isEmpty() || args.getFirst().startsWith("--")) invalid();
                value = args.removeFirst();
            }
            result.put(option, value);
        }
        if (result.keySet().stream()
                        .filter(
                                Set.of("--app", "--db", "--all", "--running", "--stopped")
                                        ::contains)
                        .count()
                > 1) invalid();
        if (command.equals("validate")
                && result.keySet().stream()
                                .filter(Set.of("--env", "--all", "--docker")::contains)
                                .count()
                        > 1) invalid();
        if (command.equals("env") && "generate".equals(result.get("sub")) && result.size() > 1)
            invalid();
        if (command.equals("bootstrap")
                && result.containsKey("--all")
                && (result.containsKey("--env") || result.containsKey("--build"))) invalid();
        if (result.containsKey("--timeout")) positive(result.get("--timeout"));
        if (result.containsKey("--tail")) positive(result.get("--tail"));
        if (command.equals("iam")
                && !result.keySet()
                        .containsAll(Set.of("--username", "--password-file", "--tenant")))
            invalid();
        return result;
    }

    /**
     * Lists owned app, collector and offline-operation records, applying the requested
     * running/stopped filter without signalling processes.
     */
    private static void processes(Settings settings, Map<String, String> options)
            throws IOException {
        for (String name : List.of("app", "collector", "operation")) {
            var state =
                    ProcessState.read(
                            settings.path("INUZ_RUNTIME_DIR").resolve(name + ".process"), settings);
            if (state.isEmpty()) continue;
            boolean running = state.get().verified().isPresent();
            if (options.containsKey("--running") && !running
                    || options.containsKey("--stopped") && running) continue;
            System.out.println(
                    name
                            + " pid="
                            + state.get().pid()
                            + " started="
                            + state.get().started()
                            + " state="
                            + (running ? "RUNNING" : "STOPPED"));
        }
    }

    /**
     * Reads recognized log files and applies supported package/tag/tail filters; it does not
     * implement follow or since behavior.
     */
    private static void logs(Settings settings, Map<String, String> options) throws IOException {
        String owner = options.get("--package"), tag = options.get("--label");
        if (owner != null
                && !Arrays.asList(settings.get("INUZ_LOG_PACKAGES").split(",")).contains(owner))
            invalid();
        Set<String> tags = new HashSet<>();
        for (String source :
                List.of(
                        "backend",
                        "cli",
                        "gradle",
                        "dependencies",
                        "docker",
                        "settings",
                        "logging")) {
            for (String level : List.of("INFO", "WARN", "ERROR"))
                tags.add(
                        LogEvent.create(
                                        source,
                                        source.equals("backend")
                                                ? "platform.core"
                                                : "tools." + source,
                                        level,
                                        "",
                                        "")
                                .tag());
        }
        if (tag != null && !tags.contains(tag)) invalid();
        Path root = settings.path("INUZ_LOG_ROOT");
        PrivateFiles.noLinks(root);
        if (!Files.isDirectory(root)) {
            System.out.println("No owned log segments exist.");
            return;
        }
        ArrayDeque<String> lines = new ArrayDeque<>();
        int tail = positive(options.getOrDefault("--tail", "100"));
        try (var files = Files.walk(root)) {
            for (Path path : files.filter(p -> p.toString().endsWith(".log")).sorted().toList()) {
                PrivateFiles.noLinks(path);
                Path metadata = path.resolveSibling(path.getFileName() + ".meta");
                PrivateFiles.noLinks(metadata);
                if (!Files.isRegularFile(metadata)) continue;
                Properties info = new Properties();
                try (var reader = Files.newBufferedReader(metadata)) {
                    info.load(reader);
                }
                if (!settings.get("INUZ_PROJECT_NAME").equals(info.getProperty("owner"))) continue;
                try (var input = Files.lines(path)) {
                    for (var iterator = input.iterator(); iterator.hasNext(); ) {
                        String line = iterator.next();
                        String header =
                                line.contains("\"message\":")
                                        ? line.substring(0, line.indexOf("\"message\":"))
                                        : line.contains("message=")
                                                ? line.substring(0, line.indexOf("message="))
                                                : "";
                        if (owner != null
                                && !header.contains("\"package\":\"" + owner + "\"")
                                && !header.contains("package=" + owner + " ")) continue;
                        if (tag != null
                                && !header.contains("\"tag\":\"" + tag + "\"")
                                && !header.contains(" " + tag + " ")) continue;
                        if (options.containsKey("--app")
                                && !header.contains("platform.")
                                && !header.contains("feature.")) continue;
                        for (String prefix : List.of("INUZ_DB", "INUZ_DB_MIGRATION")) {
                            if (!settings.get(prefix + "_PASSWORD").isEmpty()
                                    || !settings.get(prefix + "_PASSWORD_FILE").isEmpty())
                                line = line.replace(settings.password(prefix), "<redacted>");
                        }
                        lines.addLast(line);
                        if (lines.size() > tail) lines.removeFirst();
                    }
                }
            }
        }
        lines.forEach(System.out::println);
    }

    /**
     * Resolves controlled manual topics inside the document tree and prints the selected content
     * without needing a running service.
     */
    private static void docs(Path root, List<String> input) {
        Map<String, String> pages =
                Map.ofEntries(
                        Map.entry("--architecture", "design/ARCHITECTURE.md"),
                        Map.entry("--deployment", "operations/OPERATIONS_AND_TESTING.md"),
                        Map.entry("--docker", "operations/RUNTIME_MODES.md"),
                        Map.entry("--environment", "operations/SETTINGS.md"),
                        Map.entry("--database", "design/TENANCY_AND_DATA.md"),
                        Map.entry("--security", "design/IDENTITY_AND_SECURITY.md"),
                        Map.entry("--commands", "operations/CLI_CONTRACT.md"),
                        Map.entry("--troubleshooting", "operations/OPERATIONS_AND_TESTING.md"),
                        Map.entry("--settings", "operations/SETTINGS.md"),
                        Map.entry("--logging", "operations/LOGGING.md"),
                        Map.entry("--diagnostics", "reference/diagnostics/INDEX.md"),
                        Map.entry("--runtime", "operations/RUNTIME_MODES.md"));
        if (input.size() > 1 || !input.isEmpty() && !pages.containsKey(input.getFirst())) invalid();
        System.out.println(
                root.resolve("documents")
                        .resolve(input.isEmpty() ? "INDEX.md" : pages.get(input.getFirst())));
    }

    /**
     * Validates a positive bounded CLI numeric option, without echoing arbitrary argument content
     * on failure.
     */
    private static int positive(String value) {
        try {
            if (!value.matches("[0-9]+") || Integer.parseInt(value) < 1) invalid();
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            invalid();
            return 0;
        }
    }

    /**
     * Prints the bundled supported command overview without requiring settings or runtime
     * resources.
     */
    private static void help() throws IOException {
        try (var stream = InuzCli.class.getResourceAsStream("help.txt")) {
            System.out.print(
                    new String(
                            Objects.requireNonNull(stream).readAllBytes(),
                            java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    /**
     * Selects the requested command-group paragraphs from the same bundled help source, including
     * database and identity commands.
     */
    private static void filteredHelp(String group) throws IOException {
        Set<String> prefixes =
                switch (group) {
                    case "--lifecycle" -> Set.of("Bootstrap:", "Native lifecycle:");
                    case "--monitoring" -> Set.of("Observation:");
                    case "--database" -> Set.of("Database:", "Identity:");
                    default -> Set.of("Configuration:", "Preflight:");
                };
        try (var stream = InuzCli.class.getResourceAsStream("help.txt")) {
            boolean selected = false;
            for (String line :
                    new String(
                                    Objects.requireNonNull(stream).readAllBytes(),
                                    java.nio.charset.StandardCharsets.UTF_8)
                            .split("\n")) {
                if (!line.startsWith(" ")) selected = prefixes.stream().anyMatch(line::startsWith);
                if (selected) System.out.println(line);
            }
        }
    }

    /**
     * Resolves a fixed key from the shared runtime bundle so help and diagnostics use the same
     * source.
     */
    private static String message(String key) {
        return ResourceBundle.getBundle("els.inuz.tools.runtime.messages").getString(key);
    }

    /** Throws the stable invalid-command diagnostic before the command can mutate state. */
    private static void invalid() {
        throw new RuntimeFailure("INUZ-CLI-E0002", 2, "");
    }
}
