package els.inuz.tools.runtime.process;

import els.inuz.tools.runtime.configuration.Settings;

import java.nio.file.Path;
import java.util.List;

/**
 * Selected native service metadata used by the common execution entry point.
 *
 * <p>The current registry selects an external PostgreSQL dependency and the application JAR. A
 * managed database is described by configuration but rejected by NativeDriver until an
 * implementation exists.
 *
 * @param id the stable service identifier used by the CLI
 * @param managed whether the selected driver is expected to own the service lifecycle
 * @param dependencies the service IDs that must be available first
 * @param artifact the application artifact path, or null for an external dependency
 */
public record ServiceDescriptor(
        String id, boolean managed, List<String> dependencies, Path artifact) {
    /**
     * Builds the current dependency-first service selection without starting anything.
     *
     * @param settings the validated service/artifact selection
     * @return the external database descriptor followed by the application descriptor
     */
    public static List<ServiceDescriptor> selected(Settings settings) {
        return List.of(
                new ServiceDescriptor("db", settings.bool("INUZ_DB_MANAGED"), List.of(), null),
                new ServiceDescriptor("app", true, List.of("db"), settings.path("INUZ_APP_JAR")));
    }
}
