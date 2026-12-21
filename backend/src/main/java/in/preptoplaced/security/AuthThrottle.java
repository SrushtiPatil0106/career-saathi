package in.preptoplaced.security;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Local, single-server limit. Use shared counters for a multi-instance deployment. */
@Component
class AuthThrottle {
    private static final long WINDOW = Duration.ofMinutes(1).toNanos();
    private final Map<String, Integer> counts = new HashMap<>();
    private long started = System.nanoTime();

    synchronized void check(String address, String account) {
        if (System.nanoTime() - started >= WINDOW) {
            counts.clear();
            started = System.nanoTime();
        }
        // Run before BCrypt and bound memory even under a flood of unique email addresses.
        if (counts.size() >= 16_384
                || counts.merge("ip:" + address, 1, Integer::sum) > 60
                || counts.merge("account:" + account, 1, Integer::sum) > 10) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Please try again in a minute.");
        }
    }
}
