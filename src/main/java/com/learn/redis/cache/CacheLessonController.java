package com.learn.redis.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/cache")
public class CacheLessonController {

    private final StringRedisTemplate redis;
    private final ProductCatalog catalog;
    private final ObjectMapper mapper;

    public CacheLessonController(StringRedisTemplate redis, ProductCatalog catalog, ObjectMapper mapper) {
        this.redis = redis;
        this.catalog = catalog;
        this.mapper = mapper;
    }

    public record TimedProduct(Product product, long tookMillis, String servedFrom, boolean cacheHit) {
    }

    @GetMapping("/manual/{id}")
    public LessonResponse<TimedProduct> manual(@PathVariable String id) {
        String productId = Names.safe(id);
        String key = "lab:cache:product:" + productId;
        long start = System.nanoTime();
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                Product product = mapper.readValue(cached, Product.class);
                return new LessonResponse<>(
                        "cache",
                        "Cache-aside: the application checks Redis first. A hit skips the slow database. You wrote this path yourself, so the key name is yours.",
                        List.of("GET " + key),
                        new TimedProduct(product, elapsed(start), "redis", true)
                );
            }
            Product product = catalog.loadFromDatabase(productId);
            redis.opsForValue().set(key, mapper.writeValueAsString(product), Duration.ofSeconds(30));
            return new LessonResponse<>(
                    "cache",
                    "On a miss, load the product, then SET it with a 30 second expiry. The next call is a hit until the key expires. Caching a value that can change means you also need a way to delete it.",
                    List.of("GET " + key, "SET " + key + " <json> EX 30"),
                    new TimedProduct(product, elapsed(start), "database, then stored for 30s", false)
            );
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read or write the cached product JSON.");
        }
    }

    @GetMapping("/spring/{id}")
    public LessonResponse<TimedProduct> spring(@PathVariable String id) {
        String productId = Names.safe(id);
        String key = "products::" + productId;
        boolean hit = Boolean.TRUE.equals(redis.hasKey(key));
        long start = System.nanoTime();
        Product product = catalog.findCached(productId);
        return new LessonResponse<>(
                "cache",
                "@Cacheable on ProductCatalog.findCached is the same cache-aside pattern, written as a Spring annotation. The key is the cache name, two colons, then the id. The value expires after 30 seconds because RedisConfig set that TTL. Call this twice and compare tookMillis.",
                hit ? List.of("GET " + key) : List.of("GET " + key, "SET " + key + " <json> EX 30"),
                new TimedProduct(product, elapsed(start), hit ? "redis" : "database, then stored by Spring Cache", hit)
        );
    }

    @DeleteMapping("/{id}")
    public LessonResponse<Map<String, Boolean>> evict(@PathVariable String id) {
        String productId = Names.safe(id);
        String manualKey = "lab:cache:product:" + productId;
        String springKey = "products::" + productId;
        boolean hadManual = Boolean.TRUE.equals(redis.hasKey(manualKey));
        boolean hadSpring = Boolean.TRUE.equals(redis.hasKey(springKey));
        redis.delete(manualKey);
        catalog.evict(productId);
        Map<String, Boolean> result = new LinkedHashMap<>();
        result.put("removedManualKey", hadManual);
        result.put("removedSpringKey", hadSpring);
        return new LessonResponse<>(
                "cache",
                "When the product changes, delete the cached copy or readers keep the old one until the TTL. @CacheEvict removes the Spring Cache entry. The manual key is a normal DEL.",
                List.of("DEL " + manualKey, "DEL " + springKey),
                result
        );
    }

    private static long elapsed(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }
}
