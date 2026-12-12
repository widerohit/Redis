package com.learn.redis.ratelimit;

import com.learn.redis.support.LessonResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/ratelimit")
public class RateLimitLessonController {

    static final int LIMIT = 5;
    static final int WINDOW_SECONDS = 10;

    private final StringRedisTemplate redis;

    public RateLimitLessonController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record RateView(
            boolean allowed,
            long used,
            long limit,
            long remaining,
            long retryAfterSeconds,
            String message
    ) {
    }

    @GetMapping("/hello")
    public ResponseEntity<LessonResponse<RateView>> hello(HttpServletRequest request) {
        String ip = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        String key = "lab:ratelimit:" + ip.replaceAll("[^A-Za-z0-9:._-]", "_");
        Long used = redis.opsForValue().increment(key);
        long count = used == null ? 1 : used;
        Long ttl = redis.getExpire(key);
        List<String> commands = new ArrayList<>();
        commands.add("INCR " + key);
        if (ttl == null || ttl < 0) {
            redis.expire(key, Duration.ofSeconds(WINDOW_SECONDS));
            ttl = (long) WINDOW_SECONDS;
            commands.add("EXPIRE " + key + " " + WINDOW_SECONDS);
        } else {
            commands.add("TTL " + key);
        }
        boolean allowed = count <= LIMIT;
        long remaining = Math.max(0, LIMIT - count);
        RateView view = new RateView(
                allowed,
                count,
                LIMIT,
                remaining,
                ttl,
                allowed
                        ? remaining + " call" + (remaining == 1 ? "" : "s") + " left in this " + WINDOW_SECONDS + "s window."
                        : "Blocked until the window ends in " + ttl + "s."
        );
        LessonResponse<RateView> body = new LessonResponse<>(
                "rate-limit",
                "A fixed window is a counter plus an expiry. The first INCR creates the key and EXPIRE starts 10 seconds. More calls only increment, so the limit is shared by every app instance. Five calls work, the sixth returns HTTP 429. A burst at the edge of two windows can allow about twice the limit. Sliding windows are stricter.",
                commands,
                view
        );
        if (!allowed) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", Long.toString(Math.max(ttl, 0)))
                    .body(body);
        }
        return ResponseEntity.ok(body);
    }
}
