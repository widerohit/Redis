package com.learn.redis.pubsub;

import com.learn.redis.support.LessonResponse;
import com.learn.redis.support.Names;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pubsub")
public class PubSubLessonController {

    private final StringRedisTemplate redis;
    private final ChatListener chatListener;

    public PubSubLessonController(StringRedisTemplate redis, ChatListener chatListener) {
        this.redis = redis;
        this.chatListener = chatListener;
    }

    public record ChatRequest(String channel, String message) {
    }

    @PostMapping("/messages")
    public LessonResponse<Map<String, Object>> publish(@RequestBody ChatRequest request) {
        String channelName = Names.safe(request.channel());
        String message = Names.text(request.message(), 200, "Message");
        String channel = "chat:" + channelName;
        String history = "lab:chat:" + channelName;
        redis.opsForList().leftPush(history, message);
        redis.opsForList().trim(history, 0, 19);
        Long receivers = redis.convertAndSend(channel, message);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("channel", channel);
        result.put("receivers", receivers == null ? 0 : receivers);
        return new LessonResponse<>(
                "pubsub",
                "PUBLISH delivers the message to subscribers who are connected at that moment, then Redis forgets it. Receivers counts those connections. This app subscribed with PSUBSCRIBE chat:* when it started, so you should see at least 1. A redis-cli SUBSCRIBE chat:lobby session counts too. The list below is a separate copy for history. Offline clients miss the live message.",
                List.of(
                        "LPUSH " + history + " " + Names.quote(message),
                        "LTRIM " + history + " 0 19",
                        "PUBLISH " + channel + " " + Names.quote(message)
                ),
                result
        );
    }

    @GetMapping("/live")
    public LessonResponse<List<ChatListener.Received>> live() {
        return new LessonResponse<>(
                "pubsub",
                "This inbox lives in the Spring process. ChatListener filled it when PUBLISH arrived. It is not a Redis read. Restart the app and the inbox is empty even if the history list still has messages.",
                List.of("PSUBSCRIBE chat:*"),
                chatListener.recent()
        );
    }

    @GetMapping("/{channel}/history")
    public LessonResponse<List<String>> history(@PathVariable String channel) {
        String key = "lab:chat:" + Names.safe(channel);
        List<String> messages = redis.opsForList().range(key, 0, 19);
        return new LessonResponse<>(
                "pubsub",
                "The publisher wrote this list itself. Pub/Sub did not store it. Use a list, stream, or another structure when a message must survive for someone who connects later.",
                List.of("LRANGE " + key + " 0 19"),
                messages == null ? List.of() : messages
        );
    }
}
