package com.learn.redis.keys;

import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.connection.DataType;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/keys")
public class KeyController {

    private final StringRedisTemplate redis;

    public KeyController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record KeyView(String key, String type, long ttlSeconds, Object value) {
    }

    public record Deleted(long removed) {
    }

    @GetMapping
    public LessonResponse<List<String>> list() {
        List<String> keys = new ArrayList<>();
        keys.addAll(scan("lab:*"));
        keys.addAll(scan("products::*"));
        keys.sort(String::compareTo);
        return new LessonResponse<>(
                "keys",
                "SCAN walks keys a page at a time. KEYS looks the same but blocks Redis until it finishes, so production code uses SCAN. This list is only the lab prefix. Other databases on this Redis stay untouched.",
                List.of("SCAN MATCH lab:*", "SCAN MATCH products::*"),
                keys
        );
    }

    @GetMapping("/inspect")
    public LessonResponse<KeyView> inspect(@RequestParam String key) {
        Names.labKey(key);
        DataType type = redis.type(key);
        DataType resolved = type == null ? DataType.NONE : type;
        Long ttl = redis.getExpire(key);
        Object value = switch (resolved) {
            case STRING -> redis.opsForValue().get(key);
            case HASH -> redis.opsForHash().entries(key);
            case LIST -> redis.opsForList().range(key, 0, 30);
            case SET -> redis.opsForSet().members(key);
            case ZSET -> zsetPreview(key);
            default -> null;
        };
        return new LessonResponse<>(
                "keys",
                "TYPE tells you which structure lives at this key. TTL is the remaining life in seconds: -1 never expires, -2 the key is missing. The same key cannot be a string and a hash at once.",
                List.of("TYPE " + key, "TTL " + key),
                new KeyView(key, resolved.code(), ttl == null ? -2 : ttl, value)
        );
    }

    @DeleteMapping
    public LessonResponse<Deleted> delete(@RequestParam String key) {
        Names.labKey(key);
        Boolean removed = redis.delete(key);
        return new LessonResponse<>(
                "keys",
                "DEL removes one key. The structure under it goes away with it.",
                List.of("DEL " + key),
                new Deleted(Boolean.TRUE.equals(removed) ? 1 : 0)
        );
    }

    @PostMapping("/flush")
    public LessonResponse<Deleted> flush() {
        List<String> keys = new ArrayList<>();
        keys.addAll(scan("lab:*"));
        keys.addAll(scan("products::*"));
        long removed = 0;
        if (!keys.isEmpty()) {
            Long deleted = redis.delete(keys);
            removed = deleted == null ? 0 : deleted;
        }
        return new LessonResponse<>(
                "keys",
                "This deletes only lab: and products:: keys. FLUSHDB would wipe the whole Redis database, including data that is not part of this lab, so the lab does not expose it.",
                List.of("SCAN MATCH lab:*", "DEL <those keys>", "SCAN MATCH products::*", "DEL <those keys>"),
                new Deleted(removed)
        );
    }

    private List<String> scan(String pattern) {
        if (!(pattern.startsWith("lab:") || pattern.startsWith("products::"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refusing to scan outside the lab prefixes.");
        }
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(200).build();
        try (Cursor<String> cursor = redis.scan(options)) {
            while (cursor.hasNext() && keys.size() < 500) {
                keys.add(cursor.next());
            }
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not scan Redis keys.");
        }
        return keys;
    }

    private List<Map<String, Object>> zsetPreview(String key) {
        Set<ZSetOperations.TypedTuple<String>> rows = redis.opsForZSet().reverseRangeWithScores(key, 0, 20);
        List<Map<String, Object>> preview = new ArrayList<>();
        if (rows == null) {
            return preview;
        }
        for (ZSetOperations.TypedTuple<String> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("member", row.getValue());
            item.put("score", row.getScore());
            preview.add(item);
        }
        return preview;
    }
}
