package com.learn.redis.ttl;

import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/sessions")
public class SessionLessonController {

    private final StringRedisTemplate redis;

    public SessionLessonController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record TtlRequest(Integer ttlSeconds) {
    }

    public record SessionView(boolean found, String value, long ttlSeconds) {
    }

    @PostMapping("/{user}")
    public LessonResponse<SessionView> open(@PathVariable String user, @RequestBody(required = false) TtlRequest request) {
        String key = "lab:session:" + Names.safe(user);
        int ttl = request == null || request.ttlSeconds() == null ? 20 : request.ttlSeconds();
        if (ttl < 5 || ttl > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pick a TTL between 5 and 120 seconds so you can watch the key expire.");
        }
        redis.opsForValue().set(key, "signed-in", Duration.ofSeconds(ttl));
        return new LessonResponse<>(
                "ttl",
                "Keys can expire. SET with EX stores the value and starts a countdown in one command. When the timer hits zero, Redis deletes the key. You do not run a cleanup job. The older command name for this is SETEX.",
                List.of("SET " + key + " \"signed-in\" EX " + ttl),
                new SessionView(true, "signed-in", ttl)
        );
    }

    @GetMapping("/{user}")
    public LessonResponse<SessionView> read(@PathVariable String user) {
        String key = "lab:session:" + Names.safe(user);
        String value = redis.opsForValue().get(key);
        Long ttl = redis.getExpire(key);
        long seconds = ttl == null ? -2 : ttl;
        return new LessonResponse<>(
                "ttl",
                "TTL reports the remaining seconds. -1 would mean the key exists and never expires. -2 means the key is already gone. Refresh this after the countdown and the session disappears on its own.",
                List.of("GET " + key, "TTL " + key),
                new SessionView(value != null, value, seconds)
        );
    }
}
