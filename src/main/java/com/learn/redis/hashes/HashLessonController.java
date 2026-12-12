package com.learn.redis.hashes;

import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hashes")
public class HashLessonController {

    private final StringRedisTemplate redis;

    public HashLessonController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record ProfileRequest(String name, String email, String city) {
    }

    public record FieldRequest(String value) {
    }

    @PutMapping("/{id}")
    public LessonResponse<Map<String, String>> save(@PathVariable String id, @RequestBody ProfileRequest request) {
        String key = "lab:profile:" + Names.safe(id);
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("name", Names.text(request.name(), 60, "Name"));
        fields.put("email", Names.text(request.email(), 80, "Email"));
        fields.put("city", Names.text(request.city(), 60, "City"));
        redis.opsForHash().putAll(key, fields);
        return new LessonResponse<>(
                "hashes",
                "A hash stores field-value pairs under one key. Use it for an object you read and update by field, like a profile. HSET writes every field in one round trip. Changing city later does not rewrite name and email.",
                List.of("HSET " + key + " name " + Names.quote(fields.get("name"))
                        + " email " + Names.quote(fields.get("email"))
                        + " city " + Names.quote(fields.get("city"))),
                fields
        );
    }

    @PutMapping("/{id}/fields/{field}")
    public LessonResponse<String> updateField(
            @PathVariable String id,
            @PathVariable String field,
            @RequestBody FieldRequest request
    ) {
        String key = "lab:profile:" + Names.safe(id);
        String fieldName = Names.safe(field);
        String value = Names.text(request.value(), 80, "Value");
        redis.opsForHash().put(key, fieldName, value);
        return new LessonResponse<>(
                "hashes",
                "HSET on one field leaves the other fields alone. You do not need to read the whole object, change it, and write it back.",
                List.of("HSET " + key + " " + fieldName + " " + Names.quote(value)),
                value
        );
    }

    @GetMapping("/{id}")
    public LessonResponse<Map<String, String>> get(@PathVariable String id) {
        String key = "lab:profile:" + Names.safe(id);
        Map<Object, Object> raw = redis.opsForHash().entries(key);
        Map<String, String> fields = new LinkedHashMap<>();
        raw.forEach((field, value) -> fields.put(String.valueOf(field), String.valueOf(value)));
        return new LessonResponse<>(
                "hashes",
                "HGETALL returns every field. An empty result means the key is missing. Redis deletes a hash automatically when its last field is removed.",
                List.of("HGETALL " + key),
                fields
        );
    }
}
