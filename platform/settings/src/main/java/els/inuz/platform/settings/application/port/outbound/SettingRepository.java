package els.inuz.platform.settings.application.port.outbound;

import java.util.*;

/** Tenant-scoped persistence port; every call requires the caller's active tenant transaction. */
public interface SettingRepository {
    /**
     * Stored version including a retained reset marker.
     *
     * @param id the stable audit resource ID
     * @param key the code-registered key
     * @param value the override or null for reset-to-default
     * @param version the positive stored version
     */
    record Stored(UUID id, String key, String value, long version) {}

    /**
     * Reads one tenant-scoped override or reset marker.
     *
     * @param key the registered key
     * @return its row, or null when untouched
     */
    Stored find(String key);

    /**
     * @return all current-tenant rows, including keys no longer registered by this application
     */
    List<Stored> all();

    /**
     * Atomically inserts at expectedVersion 0, or updates an exact positive version.
     *
     * @param key the registered key
     * @param value canonical override, or null for a persistent reset marker
     * @param expectedVersion the last version read by the caller
     * @return the saved row with incremented version, or null on a concurrent/stale write
     */
    Stored save(String key, String value, long expectedVersion);
}
