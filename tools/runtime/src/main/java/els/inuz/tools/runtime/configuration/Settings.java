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

/** One immutable, validated settings snapshot shared by the CLI and application. */
public final class Settings {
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
    private static final Set<Integer> DEFAULT_PORTS =
            Set.of(80, 443, 8080, 8000, 3000, 5173, 5432, 3306, 6379, 9000, 9001, 9090);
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
    private final Path file;
    private final byte[] fingerprint;
    private final Map<String, String> values;
    private final Map<String, String> sources;
    private final List<String> ignoredEnvironment;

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

    public static Settings load(Path file, Path template, Map<String, String> environment) {
        try {
            PrivateFiles.secret(file);
            return read(file, Files.readAllBytes(file), Files.readAllBytes(template), environment);
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", file.getFileName().toString());
        }
    }

    public static Settings preview(Path file, Path template) {
        try {
            return read(file, Files.readAllBytes(template), Files.readAllBytes(template), Map.of());
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", template.getFileName().toString());
        }
    }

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

    public ZoneId logZone(String stream) {
        String standard = log(stream, "TIME_ZONE_STANDARD"), zone = log(stream, "TIME_ZONE");
        if (standard.equals("IANA") && ZoneId.getAvailableZoneIds().contains(zone))
            return ZoneId.of(zone);
        if (standard.equals("UTC_OFFSET")
                && (zone.equals("Z") || zone.matches("[+-][0-9]{2}:[0-9]{2}")))
            return ZoneOffset.of(zone);
        throw new DateTimeException("Invalid zone notation");
    }

    public String log(String stream, String suffix) {
        return values.getOrDefault(
                "INUZ_LOG_PACKAGE_" + token(stream) + "_" + suffix, get("INUZ_LOG_" + suffix));
    }

    public long logNumber(String stream, String suffix) {
        try {
            return Long.parseLong(log(stream, suffix));
        } catch (NumberFormatException e) {
            logBad(suffix);
            return 0;
        }
    }

    private static String token(String value) {
        return value.toUpperCase(Locale.ROOT).replace('.', '_');
    }

    public String get(String key) {
        return Objects.requireNonNull(values.get(key), key);
    }

    public boolean bool(String key) {
        return get(key).equals("true");
    }

    public int integer(String key) {
        long n = number(key);
        if (n > Integer.MAX_VALUE) bad(key);
        return (int) n;
    }

    public long number(String key) {
        try {
            if (!get(key).matches("[0-9]+")) bad(key);
            return Long.parseLong(get(key));
        } catch (NumberFormatException e) {
            bad(key);
            return 0;
        }
    }

    public Path path(String key) {
        return file.getParent().resolve(get(key)).normalize().toAbsolutePath();
    }

    public Path file() {
        return file;
    }

    public Map<String, String> values() {
        return values;
    }

    public String source(String key) {
        return sources.get(key);
    }

    public List<String> ignoredEnvironment() {
        return ignoredEnvironment;
    }

    public String displayed(String key) {
        return isSecret(key) && !get(key).isEmpty() ? "<redacted>" : get(key);
    }

    public static boolean isSecret(String key) {
        return key.contains("PASSWORD") || key.contains("PRIVATE_KEY");
    }

    public String contentDigest() {
        return java.util.HexFormat.of().formatHex(fingerprint);
    }

    public void unchanged() {
        try {
            if (!Arrays.equals(fingerprint, hash(Files.readAllBytes(file))))
                throw new RuntimeFailure("INUZ-SETTINGS-E0007", 5, "");
        } catch (IOException e) {
            throw RuntimeFailure.settings("E0008", "");
        }
    }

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

    private void choice(String key, String... allowed) {
        if (!Set.of(allowed).contains(get(key))) bad(key);
    }

    private void range(String key, long minimum, long maximum) {
        long n = number(key);
        if (n < minimum || n > maximum) bad(key);
    }

    private static void bad(String key) {
        throw RuntimeFailure.settings("E0003", key);
    }

    private static void logBad(String key) {
        throw new RuntimeFailure("INUZ-LOGGING-E0004", 3, key);
    }

    private static byte[] hash(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
