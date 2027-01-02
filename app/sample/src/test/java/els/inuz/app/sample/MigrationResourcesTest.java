package els.inuz.app.sample;

import static org.junit.jupiter.api.Assertions.*;

import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.util.*;
import java.util.regex.Pattern;

/** Checks selected-module migration resources before attempting a real PostgreSQL installation. */
class MigrationResourcesTest {
    /** Versioned migration names use Flyway's numeric comparison, including dotted components. */
    private static final Pattern VERSION = Pattern.compile("V([0-9]+(?:[._][0-9]+)*)__.+\\.sql");

    /**
     * Regresses a cross-module version collision and verifies that settings migrations are
     * packaged.
     */
    @Test
    void selectedMigrationVersionsAreUnique() throws Exception {
        var resources =
                new PathMatchingResourcePatternResolver()
                        .getResources("classpath*:db/migration/**/*.sql");
        assertTrue(resources.length >= 6, "Selected module migrations must be present");
        var versions = new HashMap<MigrationVersion, String>();
        boolean settingsFound = false;
        boolean notificationFound = false;
        for (var resource : resources) {
            var match = VERSION.matcher(Objects.requireNonNull(resource.getFilename()));
            assertTrue(match.matches(), resource.toString());
            var version = MigrationVersion.fromVersion(match.group(1));
            assertNull(
                    versions.putIfAbsent(version, resource.toString()),
                    "Duplicate migration version " + version);
            settingsFound |= resource.getURL().toString().contains("/platform/settings/");
            notificationFound |= resource.getURL().toString().contains("/platform/notification/");
        }
        assertTrue(settingsFound, "The selected settings module must contribute its migration");
        assertTrue(
                notificationFound,
                "The selected notification module must contribute its migration");
    }
}
