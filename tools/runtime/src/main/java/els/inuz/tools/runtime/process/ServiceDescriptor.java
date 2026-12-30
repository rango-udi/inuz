package els.inuz.tools.runtime.process;

import els.inuz.tools.runtime.configuration.Settings;

import java.nio.file.Path;
import java.util.List;

/** The shared service registry is the only integration point for future execution drivers. */
public record ServiceDescriptor(
        String id, boolean managed, List<String> dependencies, Path artifact) {
    public static List<ServiceDescriptor> selected(Settings settings) {
        return List.of(
                new ServiceDescriptor("db", settings.bool("INUZ_DB_MANAGED"), List.of(), null),
                new ServiceDescriptor("app", true, List.of("db"), settings.path("INUZ_APP_JAR")));
    }
}
