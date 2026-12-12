package com.learn.redis.support;

import java.util.List;

/**
 * Every lesson endpoint returns the same shape so the lab UI can show
 * the Redis commands Spring just ran, next to the result.
 */
public record LessonResponse<T>(
        String lesson,
        String whyThisMatters,
        List<String> redisCommands,
        T result
) {
}
