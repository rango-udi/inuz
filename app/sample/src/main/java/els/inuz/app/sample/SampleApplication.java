package els.inuz.app.sample;

import els.inuz.tools.runtime.configuration.Settings;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.modulith.Modulithic;

import java.nio.file.Path;

/**
 * Executable composition of platform modules, sample feature and native offline administration.
 *
 * <p>Use {@code ./inuz start --app --wait} after the documented PostgreSQL/key/owner setup, rather
 * than passing secrets as JVM arguments. The CLI invokes this JAR with --settings and, for an
 * offline operation, validated operation options. Startup does not generate keys or apply schema
 * changes.
 */
@SpringBootApplication
@org.springframework.boot.persistence.autoconfigure.EntityScan(
        "org.springframework.modulith.events.jpa.updating")
@Modulithic(
        systemName = "Inuz Foundation",
        additionalPackages = {"els.inuz.platform", "els.inuz.feature"},
        useFullyQualifiedModuleNames = true)
public class SampleApplication {
    /**
     * Loads the selected settings, verifies the optional file digest and dispatches either an
     * offline database/identity action or the HTTP application.
     *
     * @param args --settings path followed only by the supported offline operation argument pairs
     */
    public static void main(String[] args) {
        if (args.length < 2 || !args[0].equals("--settings"))
            throw new IllegalArgumentException("Only --settings <path> is supported");
        Path root =
                Path.of(System.getProperty("inuz.projectRoot", ".")).toAbsolutePath().normalize();
        Settings settings =
                Settings.load(
                        Path.of(args[1]), root.resolve("inuz.settings.template"), System.getenv());
        String expectedDigest = System.getProperty("inuz.settingsDigest");
        if (expectedDigest != null && !expectedDigest.equals(settings.contentDigest()))
            throw new els.inuz.tools.runtime.error.RuntimeFailure("INUZ-SETTINGS-E0007", 5, "");
        if (settings.bool("INUZ_DB_MIGRATE_ON_START"))
            throw new els.inuz.tools.runtime.error.RuntimeFailure("INUZ-CLI-E0003", 3, "");
        java.util.Map<String, String> operationOptions = new java.util.HashMap<>();
        for (int i = 2; i < args.length; i += 2) {
            if (i + 1 >= args.length
                    || !java.util.Set.of("--operation", "--username", "--password-file", "--tenant")
                            .contains(args[i])
                    || operationOptions.put(args[i], args[i + 1]) != null)
                throw new IllegalArgumentException("Invalid offline operation arguments");
        }
        String operation = operationOptions.get("--operation");
        LoggingBridge.configure(settings);
        if (operation != null
                && java.util.Set.of("migrate", "status", "info").contains(operation)) {
            DatabaseOperations.execute(settings, operation);
            return;
        }
        if (operation != null && !operation.equals("identity-bootstrap"))
            throw new IllegalArgumentException("Unknown offline operation");
        SpringApplication application = new SpringApplication(SampleApplication.class);
        if (operation != null)
            application.setWebApplicationType(org.springframework.boot.WebApplicationType.NONE);
        application.setAddCommandLineProperties(false);
        application.addInitializers(
                context -> {
                    context.getEnvironment()
                            .getPropertySources()
                            .addFirst(
                                    new MapPropertySource(
                                            "inuz.settings",
                                            selectedProperties(settings, operation)));
                    context.getBeanFactory().registerSingleton("inuzSettings", settings);
                });
        int exit = 0;
        try (var context = operation == null ? null : application.run()) {
            if (operation == null) {
                application.run();
                return;
            }
            try {
                String password =
                        operatorPassword(
                                Path.of(
                                        java.util.Objects.requireNonNull(
                                                operationOptions.get("--password-file"))));
                context.getBean(
                                els.inuz.platform.iam.contract.identity.IdentityAdministration
                                        .class)
                        .bootstrap(
                                operationOptions.get("--tenant"),
                                operationOptions.get("--username"),
                                password);
                System.out.println("Initial tenant owner was created.");
            } catch (els.inuz.platform.core.contract.error.BusinessException failure) {
                var text =
                        context.getBean(els.inuz.platform.core.contract.error.ErrorMessages.class)
                                .resolve(failure.error(), java.util.Locale.ENGLISH);
                System.err.println(
                        "[CLI-ERR] " + text.code() + " " + text.message() + " " + text.action());
                exit = 1;
            } catch (els.inuz.tools.runtime.error.RuntimeFailure failure) {
                System.err.println("[CLI-ERR] " + failure.code() + " " + failure.getMessage());
                exit = failure.exitCode();
            } catch (java.io.IOException failure) {
                var diagnostic =
                        els.inuz.tools.runtime.error.RuntimeFailure.settings(
                                "E0008", "--password-file");
                System.err.println(
                        "[CLI-ERR] " + diagnostic.code() + " " + diagnostic.getMessage());
                exit = 3;
            }
        } catch (Exception ex) {
            System.err.println("[CLI-ERR] INUZ-CLI-E0012 Offline identity operation failed.");
            exit = 1;
        }
        if (exit != 0) System.exit(exit);
    }

    /**
     * Reads one protected UTF-8 operator-password file, removes a single trailing LF/CRLF and
     * preserves meaningful spaces.
     *
     * @param file the existing non-symlink protected password file, at most 4,096 bytes
     * @return the single nonempty password line; never log the result
     * @throws java.io.IOException if the protected file cannot be read
     * @throws els.inuz.tools.runtime.error.RuntimeFailure if the file has invalid size or line
     *     structure
     */
    static String operatorPassword(Path file) throws java.io.IOException {
        els.inuz.tools.runtime.filesystem.PrivateFiles.secret(file);
        if (java.nio.file.Files.size(file) > 4096)
            throw els.inuz.tools.runtime.error.RuntimeFailure.settings("E0003", "--password-file");
        String password = java.nio.file.Files.readString(file);
        if (password.endsWith("\r\n")) password = password.substring(0, password.length() - 2);
        else if (password.endsWith("\n")) password = password.substring(0, password.length() - 1);
        if (password.isEmpty() || password.contains("\n") || password.contains("\r"))
            throw els.inuz.tools.runtime.error.RuntimeFailure.settings("E0003", "--password-file");
        return password;
    }

    /**
     * Builds normal application properties, replacing the DataSource account and disabling event
     * replay only for the non-HTTP offline identity context.
     */
    private static java.util.Map<String, Object> selectedProperties(
            Settings settings, String operation) {
        var properties = new java.util.HashMap<>(ApplicationSettings.properties(settings));
        if (operation != null) {
            properties.put("spring.datasource.username", settings.get("INUZ_DB_MIGRATION_USER"));
            properties.put("spring.datasource.password", settings.password("INUZ_DB_MIGRATION"));
            properties.put("spring.modulith.events.republish-outstanding-events-on-restart", false);
        }
        return properties;
    }
}
