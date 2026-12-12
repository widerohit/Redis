package com.learn.redis.strings;

import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/strings")
public class StringLessonController {

    private final StringRedisTemplate redis;

    public StringLessonController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record SetRequest(String key, String value) {
    }

    public record ValueView(boolean found, String value) {
    }

    @PostMapping("/values")
    public LessonResponse<String> set(@RequestBody SetRequest request) {
        String key = "lab:str:" + Names.safe(request.key());
        String value = Names.text(request.value(), 200, "Value");
        redis.opsForValue().set(key, value);
        return new LessonResponse<>(
                "strings",
                "A Redis string is one key and one value. SET replaces whatever was there. The value can be text, a number, or a small JSON blob.",
                List.of("SET " + key + " " + Names.quote(value)),
                value
        );
    }

    @PostMapping("/values/if-absent")
    public LessonResponse<ValueView> setIfAbsent(@RequestBody SetRequest request) {
        String key = "lab:str:" + Names.safe(request.key());
        String value = Names.text(request.value(), 200, "Value");
        Boolean created = redis.opsForValue().setIfAbsent(key, value);
        boolean wrote = Boolean.TRUE.equals(created);
        String current = redis.opsForValue().get(key);
        return new LessonResponse<>(
                "strings",
                "SET NX writes only when the key is missing. It is the start of a lock, not a full lock: a real lock also stores an owner token and an expiry so a crashed process does not hold the key forever.",
                List.of("SET " + key + " " + Names.quote(value) + " NX"),
                new ValueView(current != null, wrote ? value : current)
        );
    }

    @GetMapping("/values/{key}")
    public LessonResponse<ValueView> get(@PathVariable String key) {
        String redisKey = "lab:str:" + Names.safe(key);
        String value = redis.opsForValue().get(redisKey);
        return new LessonResponse<>(
                "strings",
                "GET returns the value, or nil when the key does not exist. Nil is not an error. Missing keys cost almost nothing in Redis.",
                List.of("GET " + redisKey),
                new ValueView(value != null, value)
        );
    }

    @PostMapping("/counters/{name}/incr")
    public LessonResponse<Long> increment(@PathVariable String name) {
        String key = "lab:counter:" + Names.safe(name);
        Long value = redis.opsForValue().increment(key);
        return new LessonResponse<>(
                "strings",
                "INCR is atomic. Two app instances can increment the same counter and neither update is lost. The counter is still a string; Redis parses the digits, adds one, and writes them back inside one command.",
                List.of("INCR " + key),
                value
        );
    }

    @GetMapping("/counters/{name}")
    public LessonResponse<ValueView> counter(@PathVariable String name) {
        String key = "lab:counter:" + Names.safe(name);
        String value = redis.opsForValue().get(key);
        return new LessonResponse<>(
                "strings",
                "After INCR, TYPE is still string. GET shows the digits. There is no separate integer type.",
                List.of("GET " + key),
                new ValueView(value != null, value)
        );
    }
}
