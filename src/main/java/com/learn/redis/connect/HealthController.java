package com.learn.redis.connect;

import com.learn.redis.support.LessonResponse;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final StringRedisTemplate redis;

    public HealthController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @GetMapping
    public LessonResponse<String> health() {
        String pong = redis.execute((RedisCallback<String>) connection -> connection.ping());
        return new LessonResponse<>(
                "connect",
                "PING checks the connection. PONG means Redis answered. Your controllers call StringRedisTemplate. Spring Boot wires that template to Lettuce, the driver that speaks the Redis protocol.",
                List.of("PING"),
                pong == null ? "no reply" : pong
        );
    }
}
