package els.inuz.tools.runtime.configuration;

import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.filesystem.PrivateFiles;
import els.inuz.tools.runtime.logging.LogWriter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;

/**
 * Immutable selected-file settings plus explicitly allowed environment overrides.
 *
 * <pre>{@code
 * Settings defaults = Settings.preview(
 *     Path.of("inuz.settings"), Path.of("inuz.settings.template"));
 * int apiPort = defaults.integer("INUZ_API_PORT"); // 18720 in the template
 * }</pre>
 *
 * <p>Run the example from the repository root; preview reads the template but creates no settings
 * file. For actual operations use load with a protected existing file. Relative paths resolve
 * beside that selected file. Raw values may contain secrets: use displayed for diagnostics, never
 * print values().
 */
public final class Settings {
    /**
     * Registered keys whose values may be empty until a runtime operation needs them; the keys
     * themselves remain required.
     */
    private static final Set<String> OPTIONAL =
            Set.of(
                    "INUZ_APP_UPDATE_SOURCE",
                    "INUZ_APP_UPDATE_SHA256",
                    "INUZ_DB_PASSWORD",
                    "INUZ_DB_PASSWORD_FILE",
                    "INUZ_DB_MIGRATION_PASSWORD",
                    "INUZ_DB_MIGRATION_PASSWORD_FILE",
                    "INUZ_DB_SSL_ROOT_CERT",
                    "INUZ_JWT_PRIVATE_KEY_FILE",
                    "INUZ_JWT_PUBLIC_KEY_FILE");

    /**
     * Common service defaults reserved by project policy; listeners use explicitly selected
     * alternative ports.
     */
    private static final Set<Integer> DEFAULT_PORTS =
            Set.of(80, 443, 8080, 8000, 3000, 5173, 5432, 3306, 6379, 9000, 9001, 9090);

    /** Logging suffixes allowed as per-package overrides under package routing. */
    private static final Set<String> OVERRIDES =
            Set.of(
                    "MAX_FILE_BYTES",
                    "MAX_TOTAL_BYTES",
                    "MAX_FILES_PER_STREAM",
                    "OVERWRITE_THRESHOLD_PERCENT",
                    "ROTATION_MODE",
                    "ROTATION_HOURS",
                    "ROTATION_DAYS",
                    "TIME_ZONE_STANDARD",
                    "TIME_ZONE");

    /** The absolute normalized selected-file path, also the base for relative configured paths. */
    private final Path file;

    /** SHA-256 of the original file bytes only; environment overrides are not included. */
    private final byte[] fingerprint;

    /** Validated immutable effective values, including accepted overrides and possible secrets. */
    private final Map<String, String> values;

    /** Per-key origin labels, settings or environment, without duplicating values. */
    private final Map<String, String> sources;

    /** Names of ignored INUZ variables under deny policy; their values are never retained here. */
    private final List<String> ignoredEnvironment;

    /**
     * Copies values/origins into immutable containers, fingerprints source bytes and validates
     * syntax, bounds and cross-option relationships.
     */
    private Settings(
            Path file,
            byte[] bytes,
            Map<String, String> values,
            Map<String, String> sources,
            List<String> ignored) {
        this.file = file.toAbsolutePath().normalize();
        this.fingerprint = hash(bytes);
        this.values = Collections.unmodifiableMap(new TreeMap<>(values));
        this.sources = Map.copyOf(sources);
        this.ignoredEnvironment = List.copyOf(ignored);
        validate();
    }

    /**
     * Reads a protected selected file and the key-registration template; it never creates either
     * file.
     *
     * @param file the existing non-symlink protected settings file
     * @param template the readable template declaring registered keys
     * @param environment the environment snapshot; only the selected file can enable overrides
     * @return the immutable validated effective snapshot
     * @throws RuntimeFailure if files, syntax, keys, values or cross-option rules are invalid
     */
    public static Settings load(Path file, Path template, Map<String, String> environment) {
        try {
            PrivateFiles.secret(file);
            return read(file, Files.readAllBytes(file), Files.readAllBytes(template), environment);
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", file.getFileName().toString());
        }
    }

    /**
     * Builds a read-only planning snapshot from template bytes without requiring the selected
     * target to exist.
     *
     * @param file the logical target path used as the relative-path base
     * @param template the readable default template
     * @return validated defaults for planning; unchanged() cannot validate a nonexistent target
     */
    public static Settings preview(Path file, Path template) {
        try {
            return read(file, Files.readAllBytes(template), Files.readAllBytes(template), Map.of());
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", template.getFileName().toString());
        }
    }

    /**
     * Parses file bytes, applies only the selected file's override policy, validates registered
     * keys and records each value's origin.
     */
    static Settings read(
            Path file, byte[] bytes, byte[] template, Map<String, String> environment) {
        Map<String, String> values = parse(bytes);
        Set<String> registered = parse(template).keySet();
        Map<String, String> sources = new HashMap<>();
        List<String> ignored = new ArrayList<>();
        values.keySet().forEach(key -> sources.put(key, "settings"));
        boolean allow = "allow".equals(values.get("INUZ_SETTINGS_ENV_POLICY"));
        environment.forEach(
                (key, value) -> {
                    if (!key.startsWith("INUZ_")) return;
                    if (allow) {
                        if (!registered.contains(key) && !key.startsWith("INUZ_LOG_PACKAGE_")) {
                            throw RuntimeFailure.settings("E0002", key);
                        }
                        literal(value, key);
                        values.put(key, value.trim());
                        sources.put(key, "environment");
                    } else ignored.add(key);
                });
        for (String key : values.keySet()) {
            if (!registered.contains(key) && !key.startsWith("INUZ_LOG_PACKAGE_")) {
                throw RuntimeFailure.settings("E0002", key);
            }
        }
        for (String key : registered) {
            if (!values.containsKey(key)) throw RuntimeFailure.settings("E0004", key);
        }
        return new Settings(file, bytes, values, sources, ignored);
    }

    /**
     * Decodes strict UTF-8 literal key=value lines, ignoring blank/comment lines and refusing
     * duplicate names or malformed keys.
     */
    private static Map<String, String> parse(byte[] bytes) {
        String text;
        try {
            text =
                    StandardCharsets.UTF_8
                            .newDecoder()
                            .decode(java.nio.ByteBuffer.wrap(bytes))
                            .toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            throw RuntimeFailure.settings("E0001", "UTF-8");
        }
        Map<String, String> result = new LinkedHashMap<>();
        int number = 0;
        for (String raw : text.split("\\r?\\n", -1)) {
            number++;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int separator = line.indexOf('=');
            if (separator < 1) throw RuntimeFailure.settings("E0001", "line=" + number);
            String key = line.substring(0, separator).trim();
            if (!key.matches("INUZ_[A-Z0-9_]+"))
                throw RuntimeFailure.settings("E0001", "line=" + number);
            String value = line.substring(separator + 1).trim();
            literal(value, key);
            if (result.putIfAbsent(key, value) != null) throw RuntimeFailure.settings("E0001", key);
        }
        return result;
    }

    /**
     * Refuses control characters, shell substitutions, quoting and backslash expressions; settings
     * are data and are never evaluated as shell code.
     */
    private static void literal(String value, String key) {
        if (value.contains("${")
                || value.contains("$(")
                || value.contains("`")
                || value.contains("\\")
                || value.startsWith("\"")
                || value.startsWith("'")
                || value.endsWith("\"")
                || value.endsWith("'")
                || value.chars().anyMatch(c -> Character.isISOControl(c)))
            throw RuntimeFailure.settings("E0001", key);
    }

    /**
     * Checks schema, required values, enum/boolean/integer bounds, private path relationships,
     * enabled-port collisions and logging policy before the snapshot is exposed.
     */
    private void validate() {
        if (!get("INUZ_CONFIG_SCHEMA_VERSION").equals("1"))
            throw RuntimeFailure.settings("E0006", "INUZ_CONFIG_SCHEMA_VERSION");
        values.forEach(
                (key, value) -> {
                    if (value.isEmpty()
                            && !OPTIONAL.contains(key)
                            && !(key.equals("INUZ_FIXED_TENANT_ID")
                                    && get("INUZ_TENANCY_MODE").equals("multi")))
                        throw RuntimeFailure.settings("E0004", key);
                });
        choice("INUZ_ENVIRONMENT", "dev", "staging", "prod");
        choice("INUZ_SETTINGS_ENV_POLICY", "deny", "allow");
        if (!get("INUZ_PROJECT_NAME").matches("[a-z0-9-]{1,48}")) bad("INUZ_PROJECT_NAME");
        choice("INUZ_TENANCY_MODE", "single", "multi");
        choice("INUZ_AUTH_MODE", "internal_jwt");
        choice("INUZ_DEFAULT_LOCALE", "en");
        choice("INUZ_DB_SSL_MODE", "verify-full", "disable");
        if (get("INUZ_DB_SSL_MODE").equals("disable") && !get("INUZ_ENVIRONMENT").equals("dev"))
            bad("INUZ_DB_SSL_MODE");
        for (String key : List.of("INUZ_DB_NAME", "INUZ_DB_USER", "INUZ_DB_MIGRATION_USER")) {
            if (!get(key).matches("[a-zA-Z_][a-zA-Z0-9_]{0,62}")) bad(key);
        }
        for (String key :
                List.of("INUZ_APP_BIND_ADDRESS", "INUZ_DB_HOST", "INUZ_DOCKER_PUBLISH_ADDRESS")) {
            if (!get(key).matches("[a-zA-Z0-9_.:-]+")) bad(key);
        }
        if (!get("INUZ_APP_GRADLE_PROJECT").matches(":[a-z][a-z0-9-]*(:[a-z][a-z0-9-]*)+"))
            bad("INUZ_APP_GRADLE_PROJECT");
        for (String key :
                List.of(
                        "INUZ_DOCKER_ENABLED",
                        "INUZ_DB_MANAGED",
                        "INUZ_MANAGEMENT_SEPARATE_PORT",
                        "INUZ_IAM_REGISTRATION_ENABLED",
                        "INUZ_DB_MIGRATE_ON_START",
                        "INUZ_LOG_CONSOLE_ENABLED")) choice(key, "true", "false");
        for (String key : values.keySet()) {
            if (key.startsWith("INUZ_LOG_PACKAGE_")) continue;
            if (key.endsWith("_PORT") && !key.equals("INUZ_MANAGEMENT_SEPARATE_PORT")) {
                range(key, 1, 65535);
                if (DEFAULT_PORTS.contains(integer(key))) bad(key);
            } else if (key.matches(
                    ".*_(SECONDS|MILLIS|BYTES|SIZE|LENGTH|REQUESTS|DEPTH|COMPLEXITY|STRENGTH|HOURS|DAYS|PERCENT|STREAM)$")) {
                range(key, 1, Long.MAX_VALUE / 100);
            }
        }
        for (String key : values.keySet())
            if (key.endsWith("_SECONDS") || key.endsWith("_MILLIS"))
                range(key, 1, Integer.MAX_VALUE);
        for (String key :
                List.of(
                        "INUZ_DB_POOL_MAX_SIZE",
                        "INUZ_GRAPHQL_MAX_DEPTH",
                        "INUZ_GRAPHQL_MAX_COMPLEXITY",
                        "INUZ_LOG_MAX_EVENT_BYTES")) range(key, 1, Integer.MAX_VALUE);
        // PostgreSQL statement_timeout is an integer number of milliseconds.
        range("INUZ_GRAPHQL_TIMEOUT_SECONDS", 1, Integer.MAX_VALUE / 1000);
        range("INUZ_GRAPHQL_MAX_QUERY_BYTES", 1, Integer.MAX_VALUE - 1L);
        range("INUZ_GRAPHQL_MAX_PAGE_SIZE", 1, Integer.MAX_VALUE - 1L);
        range("INUZ_PASSWORD_MIN_LENGTH", 12, 72);
        range("INUZ_PASSWORD_MAX_LENGTH", number("INUZ_PASSWORD_MIN_LENGTH"), 72);
        range("INUZ_BCRYPT_STRENGTH", 10, 16);
        if (get("INUZ_DB_USER").equals(get("INUZ_DB_MIGRATION_USER")))
            bad("INUZ_DB_MIGRATION_USER");
        for (String prefix : List.of("INUZ_DB", "INUZ_DB_MIGRATION")) {
            if (!get(prefix + "_PASSWORD").isBlank() && !get(prefix + "_PASSWORD_FILE").isBlank()) {
                throw RuntimeFailure.settings("E0005", prefix + "_PASSWORD");
            }
        }
        List<String> listeners = new ArrayList<>(List.of("INUZ_API_PORT"));
        if (bool("INUZ_MANAGEMENT_SEPARATE_PORT")) listeners.add("INUZ_MANAGEMENT_PORT");
        if (get("INUZ_DB_HOST").equals(get("INUZ_APP_BIND_ADDRESS"))
                || Set.of("localhost", "127.0.0.1", "::1").contains(get("INUZ_DB_HOST")))
            listeners.add("INUZ_DB_PORT");
        if (listeners.stream().map(this::integer).distinct().count() != listeners.size())
            bad(String.join(",", listeners));
        List<Path> directories =
                List.of(
                        path("INUZ_RUNTIME_DIR"),
                        path("INUZ_DATA_DIR"),
                        path("INUZ_BACKUP_DIR"),
                        path("INUZ_LOG_ROOT"));
        for (Path directory : directories) {
            if (directory.equals(directory.getRoot()) || directory.equals(file.getParent()))
                bad("INUZ_*_DIR/INUZ_LOG_ROOT");
            try {
                PrivateFiles.noLinks(directory);
            } catch (IOException e) {
                bad("INUZ_*_DIR/INUZ_LOG_ROOT");
            }
            for (Path other : directories) {
                if (directory != other
                        && (directory.startsWith(other) || other.startsWith(directory)))
                    bad("INUZ_*_DIR/INUZ_LOG_ROOT");
            }
        }
        if (!get("INUZ_APP_UPDATE_SOURCE").isEmpty()
                && !get("INUZ_APP_UPDATE_SOURCE").matches("https://[^/@]+(?:/[^\\s]*)?"))
            bad("INUZ_APP_UPDATE_SOURCE");
        if (!get("INUZ_APP_UPDATE_SHA256").isEmpty()
                && !get("INUZ_APP_UPDATE_SHA256").matches("[a-fA-F0-9]{64}"))
            bad("INUZ_APP_UPDATE_SHA256");
        validateLogging();
    }

    /**
     * Validates routing, stream registration, per-package override names, byte budgets, event
     * headroom, rotation choices and time-zone notation together.
     */
    private void validateLogging() {
        choice("INUZ_LOG_ROUTING", "single", "package");
        choice("INUZ_LOG_FORMAT", "jsonl", "text");
        choice("INUZ_LOG_MIN_LEVEL", "INFO", "WARN", "ERROR");
        choice("INUZ_LOG_RETENTION_MODE", "overwrite_oldest", "stop");
        choice("INUZ_LOG_FAILURE_ACTION", "stop", "stderr");
        Set<String> packages = new HashSet<>(), tokens = new HashSet<>();
        for (String name : get("INUZ_LOG_PACKAGES").split(",", -1)) {
            if (!name.matches("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+")
                    || !packages.add(name)
                    || !tokens.add(token(name))) bad("INUZ_LOG_PACKAGES");
        }
        for (String key : values.keySet()) {
            if (!key.startsWith("INUZ_LOG_PACKAGE_")) continue;
            boolean known =
                    packages.stream()
                            .anyMatch(
                                    p ->
                                            OVERRIDES.stream()
                                                    .anyMatch(
                                                            s ->
                                                                    key.equals(
                                                                            "INUZ_LOG_PACKAGE_"
                                                                                    + token(p)
                                                                                    + "_"
                                                                                    + s)));
            if (!known) throw RuntimeFailure.settings("E0002", key);
            if (get("INUZ_LOG_ROUTING").equals("single")) logBad(key);
        }
        List<String> streams = new ArrayList<>(packages);
        streams.add("");
        long maximumFile = 0;
        for (String stream : streams) {
            long fileLimit = logNumber(stream, "MAX_FILE_BYTES");
            long total = logNumber(stream, "MAX_TOTAL_BYTES");
            long threshold = logNumber(stream, "OVERWRITE_THRESHOLD_PERCENT");
            if (fileLimit < 1048576
                    || total < fileLimit
                    || threshold < 1
                    || threshold > 95
                    || logNumber(stream, "MAX_FILES_PER_STREAM") < 1) logBad(stream);
            long event = number("INUZ_LOG_MAX_EVENT_BYTES");
            for (long budget : new long[] {fileLimit, total}) {
                long boundary = LogWriter.threshold(budget, threshold);
                if (event > boundary || event > budget - boundary) logBad(stream);
            }
            String mode = log(stream, "ROTATION_MODE");
            if (!Set.of("elapsed_hours", "elapsed_days", "daily", "weekly", "monthly")
                    .contains(mode)) logBad(stream);
            if (!Set.of(4L, 8L, 12L, 16L, 20L, 24L).contains(logNumber(stream, "ROTATION_HOURS")))
                logBad(stream);
            if (!Set.of(1L, 3L, 5L, 7L).contains(logNumber(stream, "ROTATION_DAYS")))
                logBad(stream);
            try {
                logZone(stream);
            } catch (DateTimeException e) {
                logBad(stream);
            }
            maximumFile = Math.max(maximumFile, fileLimit);
        }
        long root = number("INUZ_LOG_ROOT_MAX_BYTES"),
                threshold = number("INUZ_LOG_OVERWRITE_THRESHOLD_PERCENT");
        if (root < maximumFile
                || number("INUZ_LOG_MAX_EVENT_BYTES") > LogWriter.threshold(root, threshold)
                || number("INUZ_LOG_MAX_EVENT_BYTES") > root - LogWriter.threshold(root, threshold))
            logBad("INUZ_LOG_ROOT_MAX_BYTES");
    }

    /**
     * Resolves an explicitly selected IANA zone or UTC offset for a stream.
     *
     * @param stream the registered log owner, or an empty string for global policy
     * @return the validated zone
     * @throws DateTimeException if the notation does not match its declared standard
     */
    public ZoneId logZone(String stream) {
        String standard = log(stream, "TIME_ZONE_STANDARD"), zone = log(stream, "TIME_ZONE");
        if (standard.equals("IANA") && ZoneId.getAvailableZoneIds().contains(zone))
            return ZoneId.of(zone);
        if (standard.equals("UTC_OFFSET")
                && (zone.equals("Z") || zone.matches("[+-][0-9]{2}:[0-9]{2}")))
            return ZoneOffset.of(zone);
        throw new DateTimeException("Invalid zone notation");
    }

    /**
     * Selects a permitted per-package logging value, falling back to the global option.
     *
     * @param stream the registered log owner, or empty for global values
     * @param suffix the registered logging option suffix, such as {@code MAX_FILE_BYTES}
     * @return the effective literal setting
     */
    public String log(String stream, String suffix) {
        return values.getOrDefault(
                "INUZ_LOG_PACKAGE_" + token(stream) + "_" + suffix, get("INUZ_LOG_" + suffix));
    }

    /**
     * Reads an effective logging option as a decimal long.
     *
     * @param stream the registered log owner, or empty for global values
     * @param suffix the numeric logging suffix
     * @return the parsed value
     * @throws RuntimeFailure if a numeric logging value is invalid
     */
    public long logNumber(String stream, String suffix) {
        try {
            return Long.parseLong(log(stream, suffix));
        } catch (NumberFormatException e) {
            logBad(suffix);
            return 0;
        }
    }

    /**
     * Maps a registered dotted owner to its upper-case environment-key segment without changing the
     * public log-owner name.
     */
    private static String token(String value) {
        return value.toUpperCase(Locale.ROOT).replace('.', '_');
    }

    /**
     * Returns a registered effective value without redaction.
     *
     * @param key the registered full option name
     * @return the literal value; do not print secret options
     * @throws NullPointerException if the caller requests an unregistered missing key
     */
    public String get(String key) {
        return Objects.requireNonNull(values.get(key), key);
    }

    /**
     * Reads a previously validated boolean option.
     *
     * @param key the registered true/false option
     * @return true exactly for the literal true
     */
    public boolean bool(String key) {
        return get(key).equals("true");
    }

    /**
     * Reads a nonnegative decimal option and rejects values outside the Java int range.
     *
     * @param key the registered numeric option
     * @return the validated integer
     * @throws RuntimeFailure if the numeric value cannot be represented
     */
    public int integer(String key) {
        long n = number(key);
        if (n > Integer.MAX_VALUE) bad(key);
        return (int) n;
    }

    /**
     * Reads a nonnegative decimal long without accepting signs or expressions.
     *
     * @param key the registered numeric option
     * @return the parsed long
     * @throws RuntimeFailure if parsing or range representation fails
     */
    public long number(String key) {
        try {
            if (!get(key).matches("[0-9]+")) bad(key);
            return Long.parseLong(get(key));
        } catch (NumberFormatException e) {
            bad(key);
            return 0;
        }
    }

    /**
     * Resolves an option relative to the selected settings file, not the process working directory.
     *
     * @param key the registered path option
     * @return the absolute normalized path; callers still check file type, links and permissions
     */
    public Path path(String key) {
        return file.getParent().resolve(get(key)).normalize().toAbsolutePath();
    }

    /**
     * Exposes the selected path used by this snapshot.
     *
     * @return the absolute normalized settings path
     */
    public Path file() {
        return file;
    }

    /**
     * Exposes immutable raw effective values for internal configuration mapping.
     *
     * @return the complete map, including secrets; never log or serialize it for diagnostics
     */
    public Map<String, String> values() {
        return values;
    }

    /**
     * Reports how an effective option was selected.
     *
     * @param key the registered option name
     * @return settings or environment, or null if the key was not registered
     */
    public String source(String key) {
        return sources.get(key);
    }

    /**
     * Lists variable names that deny policy did not apply.
     *
     * @return the immutable ignored-name list, without variable values
     */
    public List<String> ignoredEnvironment() {
        return ignoredEnvironment;
    }

    /**
     * Applies the project's secret-name heuristic to one diagnostic value.
     *
     * @param key the registered option name
     * @return the literal value, or {@code <redacted>} for a nonempty secret-named option
     */
    public String displayed(String key) {
        return isSecret(key) && !get(key).isEmpty() ? "<redacted>" : get(key);
    }

    /**
     * Recognizes the project's PASSWORD and PRIVATE_KEY option names; it is not a general content
     * classifier.
     *
     * @param key the option name to inspect
     * @return true when the naming heuristic marks the value sensitive
     */
    public static boolean isSecret(String key) {
        return key.contains("PASSWORD") || key.contains("PRIVATE_KEY");
    }

    /**
     * Exposes the selected file-byte fingerprint for parent/child startup checks.
     *
     * @return the lower-case SHA-256 hex of file bytes; accepted environment values are not
     *     included
     */
    public String contentDigest() {
        return java.util.HexFormat.of().formatHex(fingerprint);
    }

    /**
     * Re-reads the selected file and refuses a changed or unavailable file before mutation.
     *
     * @throws RuntimeFailure if bytes differ from the snapshot or the file cannot be read
     */
    public void unchanged() {
        try {
            if (!Arrays.equals(fingerprint, hash(Files.readAllBytes(file))))
                throw new RuntimeFailure("INUZ-SETTINGS-E0007", 5, "");
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", "");
        }
    }

    /**
     * Reads one configured secret source. File sources are checked for protected permissions;
     * trailing whitespace is stripped and embedded CR/LF is rejected.
     *
     * @param prefix INUZ_DB or INUZ_DB_MIGRATION
     * @return the secret value, never suitable for display
     * @throws RuntimeFailure if the source is missing, conflicting, empty, multiline or unreadable
     */
    public String password(String prefix) {
        String literal = get(prefix + "_PASSWORD");
        if (!literal.isEmpty()) return literal;
        if (get(prefix + "_PASSWORD_FILE").isEmpty())
            throw RuntimeFailure.settings("E0004", prefix + "_PASSWORD");
        try {
            PrivateFiles.secret(path(prefix + "_PASSWORD_FILE"));
            String password = Files.readString(path(prefix + "_PASSWORD_FILE")).stripTrailing();
            if (password.isEmpty() || password.contains("\n") || password.contains("\r"))
                throw RuntimeFailure.settings("E0003", prefix + "_PASSWORD_FILE");
            return password;
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", prefix + "_PASSWORD_FILE");
        }
    }

    /**
     * Publishes template bytes as a new 0600 file using a private temporary file and a
     * non-overwriting hard link.
     *
     * @param target the absent settings target in an existing directory
     * @param template the readable template to copy
     * @param dryRun true to report target absence without writing or testing actual disk
     *     writability
     * @return true if created, or would be created in dry-run; false if another file already exists
     * @throws RuntimeFailure if links or filesystem operations are unsafe or fail
     */
    public static boolean generate(Path target, Path template, boolean dryRun) {
        try {
            PrivateFiles.noLinks(target);
            if (Files.exists(target)) return false;
            if (dryRun) return true;
            if (!Files.isDirectory(target.toAbsolutePath().getParent()))
                throw new IOException("Parent directory is missing");
            Path temp =
                    Files.createTempFile(
                            target.toAbsolutePath().getParent(),
                            ".inuz-settings-",
                            ".tmp",
                            PosixFilePermissions.asFileAttribute(
                                    PosixFilePermissions.fromString("rw-------")));
            try {
                Files.write(temp, Files.readAllBytes(template));
                // A hard-link publication is atomic and fails if another initializer won the race.
                try {
                    Files.createLink(target, temp);
                    return true;
                } catch (FileAlreadyExistsException e) {
                    return false;
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", target.getFileName().toString());
        }
    }

    /**
     * Requires an option to equal one of the literal allowed values; it does not normalize user
     * spelling.
     */
    private void choice(String key, String... allowed) {
        if (!Set.of(allowed).contains(get(key))) bad(key);
    }

    /**
     * Parses a decimal option and enforces inclusive long bounds before callers convert units or
     * types.
     */
    private void range(String key, long minimum, long maximum) {
        long n = number(key);
        if (n < minimum || n > maximum) bad(key);
    }

    /** Throws the settings invalid-value diagnostic with the key name only, never its value. */
    private static void bad(String key) {
        throw RuntimeFailure.settings("E0003", key);
    }

    /** Throws the logging invalid-policy diagnostic with safe option/owner context only. */
    private static void logBad(String key) {
        throw new RuntimeFailure("INUZ-LOGGING-E0004", 3, key);
    }

    /**
     * Computes the JDK SHA-256 file fingerprint; this helper does not authenticate the origin of a
     * settings file.
     */
    private static byte[] hash(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
