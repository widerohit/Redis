package com.learn.redis.lists;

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
@RequestMapping("/api/lists")
public class ListLessonController {

    private static final String QUEUE = "lab:queue:jobs";

    private final StringRedisTemplate redis;

    public ListLessonController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public record EventRequest(String event) {
    }

    public record JobRequest(String job) {
    }

    public record Popped(boolean found, String job) {
    }

    @PostMapping("/activity/{user}")
    public LessonResponse<Long> pushActivity(@PathVariable String user, @RequestBody EventRequest request) {
        String key = "lab:activity:" + Names.safe(user);
        String event = Names.text(request.event(), 120, "Event");
        redis.opsForList().leftPush(key, event);
        redis.opsForList().trim(key, 0, 19);
        Long length = redis.opsForList().size(key);
        return new LessonResponse<>(
                "lists",
                "LPUSH adds to the head, so the newest event is index 0. LTRIM keeps only the first 20 items. Push 25 events and the oldest ones disappear. This is a recent-activity feed, not a full history.",
                List.of(
                        "LPUSH " + key + " " + Names.quote(event),
                        "LTRIM " + key + " 0 19"
                ),
                length
        );
    }

    @GetMapping("/activity/{user}")
    public LessonResponse<List<String>> activity(@PathVariable String user) {
        String key = "lab:activity:" + Names.safe(user);
        List<String> events = redis.opsForList().range(key, 0, 19);
        return new LessonResponse<>(
                "lists",
                "LRANGE 0 19 reads the newest 20 events without removing them. A list is ordered. A set is not.",
                List.of("LRANGE " + key + " 0 19"),
                events == null ? List.of() : events
        );
    }

    @PostMapping("/queue")
    public LessonResponse<Long> enqueue(@RequestBody JobRequest request) {
        String job = Names.text(request.job(), 120, "Job");
        Long length = redis.opsForList().leftPush(QUEUE, job);
        return new LessonResponse<>(
                "lists",
                "A queue uses both ends. Producers LPUSH jobs. Workers RPOP them, which takes the oldest job. The same list type covers a feed and a queue; the commands you choose decide the behavior.",
                List.of("LPUSH " + QUEUE + " " + Names.quote(job)),
                length
        );
    }

    @PostMapping("/queue/pop")
    public LessonResponse<Popped> pop() {
        String job = redis.opsForList().rightPop(QUEUE);
        return new LessonResponse<>(
                "lists",
                "RPOP removes and returns the oldest job. Nil means the queue is empty. A real worker would call BRPOP, which waits until a job arrives instead of polling. This endpoint uses RPOP so the HTTP call returns immediately.",
                List.of("RPOP " + QUEUE),
                new Popped(job != null, job)
        );
    }
}
