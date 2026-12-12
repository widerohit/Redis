package com.learn.redis.sets;

import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/sets")
public class SetLessonController {

    private final StringRedisTemplate redis;

    public SetLessonController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record TagRequest(String tag) {
    }

    public record Membership(long size, Set<String> tags) {
    }

    @PostMapping("/items/{item}")
    public LessonResponse<Long> add(@PathVariable String item, @RequestBody TagRequest request) {
        String key = "lab:tags:" + Names.safe(item);
        String tag = Names.text(request.tag(), 40, "Tag");
        Long added = redis.opsForSet().add(key, tag);
        return new LessonResponse<>(
                "sets",
                "SADD adds a member. Adding the same tag again changes nothing: a set keeps each member once. The result is how many new members were inserted (1 or 0).",
                List.of("SADD " + key + " " + Names.quote(tag)),
                added == null ? 0L : added
        );
    }

    @GetMapping("/items/{item}")
    public LessonResponse<Membership> members(@PathVariable String item) {
        String key = "lab:tags:" + Names.safe(item);
        Set<String> tags = redis.opsForSet().members(key);
        long size = tags == null ? 0 : tags.size();
        return new LessonResponse<>(
                "sets",
                "SMEMBERS returns every member. Order is not part of the contract. Use a list when order matters, and a set when uniqueness matters.",
                List.of("SMEMBERS " + key, "SCARD " + key),
                new Membership(size, tags == null ? Set.of() : tags)
        );
    }

    @GetMapping("/intersect")
    public LessonResponse<Set<String>> intersect(
            @RequestParam String left,
            @RequestParam String right
    ) {
        String leftKey = "lab:tags:" + Names.safe(left);
        String rightKey = "lab:tags:" + Names.safe(right);
        Set<String> common = redis.opsForSet().intersect(List.of(leftKey, rightKey));
        return new LessonResponse<>(
                "sets",
                "SINTER returns members present in both sets. Tag coffee with redis and java, tag tea with java, and the intersection is java. Redis does this in the server, so you don't pull both sets into the JVM.",
                List.of("SINTER " + leftKey + " " + rightKey),
                common == null ? new LinkedHashSet<>() : common
        );
    }
}
