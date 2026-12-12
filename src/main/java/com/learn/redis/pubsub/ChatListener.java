package com.learn.redis.pubsub;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Runs on the Pub/Sub connection, not on the HTTP thread.
 * Restarting the app clears this inbox. It does not clear the Redis list.
 */
@Component
public class ChatListener implements MessageListener {

    private final Deque<Received> inbox = new ConcurrentLinkedDeque<>();

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        inbox.addFirst(new Received(channel, body, Instant.now().toString()));
        while (inbox.size() > 30) {
            inbox.removeLast();
        }
    }

    public List<Received> recent() {
        return List.copyOf(inbox);
    }

    public record Received(String channel, String message, String at) {
    }
}
