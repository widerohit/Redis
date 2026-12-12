package com.learn.redis.cache;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import java.util.Map;

/**
 * Stand-in for a slow database. The sleep makes a cache hit obvious.
 * {@code findCached} is the method Spring Cache wraps. Call it through the
 * Spring bean (from the controller), not through {@code this} inside this class,
 * or the annotation is skipped.
 */
@Service
public class ProductCatalog {

    private static final Map<String, Product> PRODUCTS = Map.of(
            "p1", new Product("p1", "Redis sticker pack", "A small pack of laptop stickers.", 900),
            "p2", new Product("p2", "Spring Boot mug", "Coffee while the application context starts.", 1800),
            "p3", new Product("p3", "Mechanical keyboard", "Loud enough to hear a cache miss.", 12900)
    );

    @Cacheable(cacheNames = "products", key = "#id")
    public Product findCached(String id) {
        return loadFromDatabase(id);
    }

    public Product loadFromDatabase(String id) {
        try {
            Thread.sleep(700);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Interrupted while reading the product catalog.");
        }
        Product product = PRODUCTS.get(id);
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown product. Try p1, p2, or p3.");
        }
        return product;
    }

    @CacheEvict(cacheNames = "products", key = "#id")
    public void evict(String id) {
        // Spring deletes products::<id> before this body runs.
    }
}
