package els.inuz.app.sample;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;

import org.flywaydb.core.Flyway;

import java.sql.*;
import java.util.*;

/**
 * Explicit offline Flyway status/info and initial migration; it never starts an HTTP context.
 *
 * <p>The native CLI copies and verifies the JAR before invoking this operation. Only migrate uses
 * the migration account for schema changes. Existing applied history plus pending migrations is
 * refused until a reviewed upgrade/backup path exists; clean and automatic history repair are not
 * provided.
 */
final class DatabaseOperations {
    /** Prevents construction of this offline-operation utility. */
    private DatabaseOperations() {}

    /**
     * Connects with the selected role, reports applied/pending counts and optionally applies the
     * supported initial migration set.
     *
     * @param settings the protected selected settings, including connection/TLS and account
     *     credentials
     * @param operation a validated {@code migrate}, {@code status} or {@code info} command
     * @throws RuntimeFailure when the operation is unsafe, settings change or database work fails
     */
    static void execute(Settings settings, String operation) {
        boolean migrate = operation.equals("migrate");
        String role = settings.get("INUZ_DB_USER");
        if (!role.matches("[a-zA-Z_][a-zA-Z0-9_]{0,62}"))
            throw RuntimeFailure.settings("E0003", "INUZ_DB_USER");
        var properties = ApplicationSettings.properties(settings);
        String url = properties.get("spring.datasource.url").toString();
        var jdbc = new Properties();
        jdbc.setProperty("user", settings.get(migrate ? "INUZ_DB_MIGRATION_USER" : "INUZ_DB_USER"));
        jdbc.setProperty("password", settings.password(migrate ? "INUZ_DB_MIGRATION" : "INUZ_DB"));
        jdbc.setProperty("sslmode", settings.get("INUZ_DB_SSL_MODE"));
        jdbc.setProperty("connectTimeout", settings.get("INUZ_DB_CONNECT_TIMEOUT_SECONDS"));
        if (!settings.get("INUZ_DB_SSL_ROOT_CERT").isEmpty())
            jdbc.setProperty("sslrootcert", settings.path("INUZ_DB_SSL_ROOT_CERT").toString());
        try (var connection = DriverManager.getConnection(url, jdbc)) {
            var dataSource =
                    new org.springframework.jdbc.datasource.SingleConnectionDataSource(
                            connection, true);
            var flyway =
                    Flyway.configure()
                            .dataSource(dataSource)
                            .defaultSchema("inuz")
                            .schemas("inuz")
                            .createSchemas(migrate)
                            .locations(
                                    "classpath:db/migration/platform/core",
                                    "classpath:db/migration/platform/iam",
                                    "classpath:db/migration/platform/settings",
                                    "classpath:db/migration/platform/notification",
                                    "classpath:db/migration/feature/sample",
                                    "classpath:db/migration/app/sample")
                            .placeholders(Map.of("appRole", role))
                            .cleanDisabled(true)
                            .load();
            if (migrate) {
                // Only initial installation or a fully applied set is supported until
                // backup/upgrade preflight exists.
                if (flyway.info().applied().length > 0 && flyway.info().pending().length > 0)
                    throw new RuntimeFailure("INUZ-CLI-E0003", 3, "");
                settings.unchanged();
                flyway.migrate();
                try (var statement = connection.createStatement()) {
                    statement.execute(
                            "GRANT USAGE ON SCHEMA inuz TO " + (char) 34 + role + (char) 34);
                    statement.execute(
                            "GRANT SELECT ON inuz.flyway_schema_history TO "
                                    + (char) 34
                                    + role
                                    + (char) 34);
                }
            }
            System.out.println(
                    "Database migrations: applied="
                            + flyway.info().applied().length
                            + ", pending="
                            + flyway.info().pending().length);
        } catch (RuntimeFailure ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RuntimeFailure("INUZ-CLI-E0010", 6, "");
        }
    }
}
