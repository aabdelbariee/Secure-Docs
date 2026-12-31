package ma.enset.securedocs.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Local per-identity throttle for the teaching/lab deployment. */
@Component
public class LoginAttemptLimiter {
    private static final int MAX_FAILURES = 5;
    private static final int MAX_TRACKED_IDENTITIES = 50_000;
    private static final long WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();
    private final LinkedHashMap<String, Window> failures = new LinkedHashMap<>(128, 0.75f, true);
    private final Clock clock;
    private final int maxTrackedIdentities;

    public LoginAttemptLimiter() { this(Clock.systemUTC(), MAX_TRACKED_IDENTITIES); }

    LoginAttemptLimiter(Clock clock) { this(clock, MAX_TRACKED_IDENTITIES); }

    public LoginAttemptLimiter(Clock clock, int maxTrackedIdentities) {
        if (maxTrackedIdentities < 1) throw new IllegalArgumentException("maxTrackedIdentities must be positive");
        this.clock = clock;
        this.maxTrackedIdentities = maxTrackedIdentities;
    }

    public synchronized boolean isBlocked(String key) {
        Window window = failures.get(key);
        if (window == null) return false;
        if (clock.millis() - window.startedAt >= WINDOW_MILLIS) {
            failures.remove(key);
            return false;
        }
        return window.count >= MAX_FAILURES;
    }

    public synchronized void recordFailure(String key) {
        long now = clock.millis();
        Window current = failures.get(key);
        if (current != null && now - current.startedAt < WINDOW_MILLIS) {
            current.count++;
            return;
        }
        if (current != null) failures.remove(key);
        if (failures.size() >= maxTrackedIdentities) {
            Iterator<Map.Entry<String, Window>> oldest = failures.entrySet().iterator();
            if (oldest.hasNext()) {
                oldest.next();
                oldest.remove();
            }
        }
        failures.put(key, new Window(now));
    }

    public synchronized void recordSuccess(String key) { failures.remove(key); }

    private static final class Window {
        private final long startedAt;
        private int count = 1;
        private Window(long startedAt) { this.startedAt = startedAt; }
    }
}
