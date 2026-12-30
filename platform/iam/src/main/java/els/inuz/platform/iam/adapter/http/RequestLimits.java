package els.inuz.platform.iam.adapter.http;

import io.github.bucket4j.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;

/**
 * Synchronized, bounded in-process token buckets for IP, account and authenticated-user keys.
 *
 * <p>Call {@code allow("account:local-owner", true)} for a login key and act on its boolean result.
 * Each bucket refills the configured allowance intervally. At 10,000 live keys, unknown keys are
 * refused instead of evicting a live bucket and resetting its allowance. This store is not shared
 * between application instances; callers must keep each key in one policy category.
 */
@Component
public final class RequestLimits {
    /**
     * One bucket and its idle-retention metadata, accessed under the enclosing limiter's monitor.
     *
     * @param bucket the Bucket4j counter for this exact key
     * @param window the idle-expiry/refill interval in nanoseconds
     * @param lastSeen the most recent System.nanoTime reading for the key
     */
    private record Entry(Bucket bucket, long window, long lastSeen) {}

    /** Live keyed bucket state, accessed only while holding this instance's monitor. */
    private final Map<String, Entry> buckets = new HashMap<>();

    /** Monotonic nanosecond deadline for the next idle-key cleanup, at most once per second. */
    private long nextSweep = System.nanoTime();

    /** Login-policy token capacity and refill amount. */
    private final long loginRequests;

    /** Login refill interval in seconds, validated before construction. */
    private final long loginWindow;

    /** API-policy token capacity and refill amount. */
    private final long apiRequests;

    /** API refill interval in seconds, validated before construction. */
    private final long apiWindow;

    /**
     * Binds capacities and intervals supplied by validated settings; buckets are created on first
     * use.
     *
     * @param loginRequests the positive login allowance per interval
     * @param loginWindow the login interval in seconds
     * @param apiRequests the positive API allowance per interval
     * @param apiWindow the API interval in seconds
     */
    public RequestLimits(
            @Value("${inuz.iam.login-requests}") long loginRequests,
            @Value("${inuz.iam.login-window}") long loginWindow,
            @Value("${inuz.iam.api-requests}") long apiRequests,
            @Value("${inuz.iam.api-window}") long apiWindow) {
        this.loginRequests = loginRequests;
        this.loginWindow = loginWindow;
        this.apiRequests = apiRequests;
        this.apiWindow = apiWindow;
    }

    /**
     * Returns the configured conservative retry interval, not the exact remaining delay of a
     * particular key.
     *
     * @param login true for login policy, false for API policy
     * @return the selected policy interval in seconds
     */
    public long retryAfter(boolean login) {
        return login ? loginWindow : apiWindow;
    }

    /**
     * Attempts to consume one token and refreshes the key's idle timestamp. Stale entries are swept
     * before admitting new keys.
     *
     * @param key the fully scoped stable key chosen by the adapter; never a password or bearer
     *     token
     * @param login true to use the login capacity/window, false for the API policy
     * @return true when one request is admitted; false for exhaustion or full-key capacity
     */
    public synchronized boolean allow(String key, boolean login) {
        long now = System.nanoTime(),
                window = (login ? loginWindow : apiWindow) * 1_000_000_000L,
                requests = login ? loginRequests : apiRequests;
        if (now - nextSweep >= 0) {
            buckets.entrySet().removeIf(e -> now - e.getValue().lastSeen() > e.getValue().window());
            nextSweep = now + 1_000_000_000L;
        }
        Entry entry = buckets.get(key);
        if (entry == null) {
            // Refuse new keys at capacity instead of evicting a live bucket and resetting its
            // allowance.
            if (buckets.size() >= 10000) return false;
            entry =
                    new Entry(
                            Bucket.builder()
                                    .addLimit(
                                            limit ->
                                                    limit.capacity(requests)
                                                            .refillIntervally(
                                                                    requests,
                                                                    Duration.ofNanos(window)))
                                    .build(),
                            window,
                            now);
        }
        buckets.put(key, new Entry(entry.bucket(), window, now));
        return entry.bucket().tryConsume(1);
    }
}
