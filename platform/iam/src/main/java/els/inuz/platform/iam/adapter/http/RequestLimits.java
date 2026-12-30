package els.inuz.platform.iam.adapter.http;

import io.github.bucket4j.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;

@Component
public final class RequestLimits {
    private record Entry(Bucket bucket, long window, long lastSeen) {}

    private final Map<String, Entry> buckets = new HashMap<>();
    private long nextSweep = System.nanoTime();
    private final long loginRequests, loginWindow, apiRequests, apiWindow;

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

    public long retryAfter(boolean login) {
        return login ? loginWindow : apiWindow;
    }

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
