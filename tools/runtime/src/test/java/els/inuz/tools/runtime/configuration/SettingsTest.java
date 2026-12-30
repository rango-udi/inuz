package els.inuz.tools.runtime.configuration;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.error.RuntimeFailure;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Checks literal settings parsing, origins, private files, numeric bounds and non-overwriting
 * initialization with synthetic inputs.
 */
class SettingsTest {
    /** JUnit-owned private directory containing temporary settings and secret fixtures. */
    @TempDir Path directory;

    /** Returns the repository template path supplied by the Gradle test-root convention. */
    private Path template() {
        return Path.of(System.getProperty("inuz.test.root"), "inuz.settings.template");
    }

    /** Selects the per-test settings path inside the private fixture directory. */
    private Path file() {
        return directory.resolve("inuz.settings");
    }

    /** Reads the current template so each test changes only the option it intends to exercise. */
    private String source() throws Exception {
        return Files.readString(template());
    }

    /**
     * Writes one protected synthetic settings file and loads it with the explicitly supplied
     * environment map.
     */
    private Settings read(String text, Map<String, String> environment) throws Exception {
        Files.writeString(file(), text);
        Files.setPosixFilePermissions(
                file(), java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        return Settings.load(file(), template(), environment);
    }

    /**
     * Verifies all registered defaults parse without pretending that absent runtime passwords are
     * available.
     */
    @Test
    void templateLoadsWithoutStartupSecrets() throws Exception {
        Settings settings = read(source(), Map.of());
        assertEquals(84, settings.values().size());
        assertFalse(settings.bool("INUZ_IAM_REGISTRATION_ENABLED"));
        assertEquals(18720, settings.integer("INUZ_API_PORT"));
        assertThrows(RuntimeFailure.class, () -> settings.password("INUZ_DB"));
    }

    /**
     * Substitutes one invalid literal and requires safe validation failure rather than acceptance
     * or value disclosure.
     *
     * @param key the registered option under test
     * @param invalid the synthetic invalid literal supplied by the parameterized case
     */
    @ParameterizedTest
    @CsvSource({
        "INUZ_API_PORT,8080",
        "INUZ_GRAPHQL_TIMEOUT_SECONDS,2147483648",
        "INUZ_GRAPHQL_TIMEOUT_SECONDS,2147484",
        "INUZ_DB_POOL_MAX_SIZE,2147483648",
        "INUZ_GRAPHQL_MAX_DEPTH,2147483648",
        "INUZ_GRAPHQL_MAX_COMPLEXITY,2147483648",
        "INUZ_LOG_MAX_EVENT_BYTES,2147483648",
        "INUZ_GRAPHQL_MAX_QUERY_BYTES,2147483647",
        "INUZ_GRAPHQL_MAX_PAGE_SIZE,2147483647",
        "INUZ_API_PORT,0",
        "INUZ_API_PORT,65536",
        "INUZ_API_PORT,abc",
        "INUZ_MANAGEMENT_SEPARATE_PORT,yes",
        "INUZ_PASSWORD_MIN_LENGTH,11",
        "INUZ_PASSWORD_MAX_LENGTH,73",
        "INUZ_BCRYPT_STRENGTH,9",
        "INUZ_GRAPHQL_MAX_DEPTH,0",
        "INUZ_LOG_OVERWRITE_THRESHOLD_PERCENT,96",
        "INUZ_LOG_ROTATION_HOURS,6",
        "INUZ_LOG_ROTATION_DAYS,2",
        "INUZ_LOG_TIME_ZONE,Europe/Unknown",
        "INUZ_LOG_TIME_ZONE_STANDARD,LOCAL",
        "INUZ_LOG_MAX_FILE_BYTES,1024",
        "INUZ_DB_MIGRATION_USER,inuz_app"
    })
    void invalidValuesAreRejectedWithoutEchoingValues(String key, String invalid) throws Exception {
        String changed = source().replaceAll("(?m)^" + key + "=.*$", key + "=" + invalid);
        assertThrows(RuntimeFailure.class, () -> read(changed, Map.of()));
    }

    /**
     * Rejects duplicate names, unknown keys and shell-style expressions, confirming no
     * expression-side marker file is created.
     */
    @Test
    void duplicatesUnknownKeysAndExpressionsAreRefused() throws Exception {
        for (String suffix :
                List.of(
                        "\nINUZ_API_PORT=18726",
                        "\nINUZ_UNKNOWN=secret",
                        "\nINUZ_DB_PASSWORD=$(touch marker)")) {
            RuntimeFailure failure =
                    assertThrows(RuntimeFailure.class, () -> read(source() + suffix, Map.of()));
            assertFalse(failure.getMessage().contains("secret"));
            assertFalse(Files.exists(directory.resolve("marker")));
        }
    }

    /**
     * Compares deny/allow snapshots, verifies origin labels and checks secret values are redacted
     * for display.
     */
    @Test
    void environmentPolicyComesFromSelectedFileAndTracksSources() throws Exception {
        Settings denied = read(source(), Map.of("INUZ_API_PORT", "18727"));
        assertEquals(18720, denied.integer("INUZ_API_PORT"));
        assertEquals(List.of("INUZ_API_PORT"), denied.ignoredEnvironment());
        Settings allowed =
                read(
                        source().replace(
                                        "INUZ_SETTINGS_ENV_POLICY=deny",
                                        "INUZ_SETTINGS_ENV_POLICY=allow"),
                        Map.of("INUZ_API_PORT", "18727", "INUZ_DB_PASSWORD", "synthetic-secret"));
        assertEquals(18727, allowed.integer("INUZ_API_PORT"));
        assertEquals("environment", allowed.source("INUZ_API_PORT"));
        assertEquals("<redacted>", allowed.displayed("INUZ_DB_PASSWORD"));
    }

    /**
     * Requires an unregistered INUZ variable to fail even when the selected file permits
     * environment overrides.
     */
    @Test
    void unknownAllowedEnvironmentKeyIsRefused() throws Exception {
        RuntimeFailure e =
                assertThrows(
                        RuntimeFailure.class,
                        () ->
                                read(
                                        source().replace(
                                                        "INUZ_SETTINGS_ENV_POLICY=deny",
                                                        "INUZ_SETTINGS_ENV_POLICY=allow"),
                                        Map.of("INUZ_UNKNOWN", "secret")));
        assertEquals("INUZ-SETTINGS-E0002", e.code());
    }

    /**
     * Changes the selected bytes after loading and requires unchanged() to refuse subsequent use.
     */
    @Test
    void settingsCannotChangeBetweenValidationAndOperation() throws Exception {
        Settings settings = read(source(), Map.of());
        Files.writeString(file(), source() + "\n# changed\n");
        assertEquals(
                "INUZ-SETTINGS-E0007",
                assertThrows(RuntimeFailure.class, settings::unchanged).code());
    }

    /**
     * Rejects simultaneous literal/file secrets and broad file permissions, then accepts an
     * explicitly protected synthetic source.
     */
    @Test
    void secretSourcesConflictAndProtectedFilesAreEnforced() throws Exception {
        assertEquals(
                "INUZ-SETTINGS-E0005",
                assertThrows(
                                RuntimeFailure.class,
                                () ->
                                        read(
                                                source().replace(
                                                                "INUZ_DB_PASSWORD=",
                                                                "INUZ_DB_PASSWORD=synthetic")
                                                        .replace(
                                                                "INUZ_DB_PASSWORD_FILE=",
                                                                "INUZ_DB_PASSWORD_FILE=password"),
                                                Map.of()))
                        .code());
        Path password = directory.resolve("password");
        Files.writeString(password, "synthetic\n");
        Files.setPosixFilePermissions(
                password, java.nio.file.attribute.PosixFilePermissions.fromString("rw-r--r--"));
        Settings settings =
                read(
                        source().replace(
                                        "INUZ_DB_PASSWORD_FILE=", "INUZ_DB_PASSWORD_FILE=password"),
                        Map.of());
        assertThrows(RuntimeFailure.class, () -> settings.password("INUZ_DB"));
        Files.setPosixFilePermissions(
                password, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        assertEquals("synthetic", settings.password("INUZ_DB"));
    }

    /**
     * Races independent initializers and requires exactly one complete 0600 publication while later
     * calls preserve existing content.
     */
    @Test
    void concurrentInitializationPublishesOneCompletePrivateFile() throws Exception {
        try (var pool = Executors.newFixedThreadPool(4)) {
            List<Callable<Boolean>> calls = new ArrayList<>();
            for (int i = 0; i < 8; i++)
                calls.add(() -> Settings.generate(file(), template(), false));
            long winners = 0;
            for (var future : pool.invokeAll(calls)) if (future.get()) winners++;
            assertEquals(1, winners);
        }
        assertEquals(source(), Files.readString(file()));
        assertEquals(
                java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"),
                Files.getPosixFilePermissions(file()));
        Files.writeString(file(), "keep");
        assertFalse(Settings.generate(file(), template(), false));
        assertEquals("keep", Files.readString(file()));
    }

    /**
     * Rejects nested unsafe storage paths, symlink ancestors and package overrides under
     * single-stream routing.
     */
    @Test
    void unsafeDirectoriesSymlinksAndSingleModeOverridesAreRefused() throws Exception {
        assertThrows(
                RuntimeFailure.class,
                () ->
                        read(
                                source().replace(
                                                "INUZ_LOG_ROOT=.inuz/logs",
                                                "INUZ_LOG_ROOT=.inuz/data/logs"),
                                Map.of()));
        Files.createSymbolicLink(directory.resolve("elsewhere"), Path.of("/tmp"));
        assertThrows(
                RuntimeFailure.class,
                () ->
                        read(
                                source().replace(
                                                "INUZ_LOG_ROOT=.inuz/logs",
                                                "INUZ_LOG_ROOT=elsewhere/logs"),
                                Map.of()));
        assertThrows(
                RuntimeFailure.class,
                () ->
                        read(
                                source() + "\nINUZ_LOG_PACKAGE_PLATFORM_IAM_MAX_FILE_BYTES=1048576",
                                Map.of()));
    }

    /**
     * Verifies an allowed package override inherits other values and rejects zone notation
     * inconsistent with its declared standard.
     */
    @Test
    void packageInheritanceAndZoneNotationAreChecked() throws Exception {
        Settings settings =
                read(
                        source().replace("INUZ_LOG_ROUTING=single", "INUZ_LOG_ROUTING=package")
                                + "\nINUZ_LOG_PACKAGE_PLATFORM_IAM_ROTATION_MODE=weekly\n",
                        Map.of());
        assertEquals("weekly", settings.log("platform.iam", "ROTATION_MODE"));
        assertEquals("daily", settings.log("platform.core", "ROTATION_MODE"));
        assertThrows(
                RuntimeFailure.class,
                () ->
                        read(
                                source().replace(
                                                "INUZ_LOG_TIME_ZONE_STANDARD=IANA",
                                                "INUZ_LOG_TIME_ZONE_STANDARD=UTC_OFFSET"),
                                Map.of()));
    }

    /** Accepts an empty fixed tenant when multi mode does not use that option. */
    @Test
    void multiTenantConfigurationDoesNotRequireAnUnusedFixedTenant() throws Exception {
        Settings settings =
                read(
                        source().replace("INUZ_TENANCY_MODE=single", "INUZ_TENANCY_MODE=multi")
                                .replace("INUZ_FIXED_TENANT_ID=local", "INUZ_FIXED_TENANT_ID="),
                        Map.of());
        assertEquals("multi", settings.get("INUZ_TENANCY_MODE"));
    }
}
