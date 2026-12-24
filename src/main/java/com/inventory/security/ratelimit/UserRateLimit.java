package com.inventory.security.ratelimit;

import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UserRateLimit {

    private final ConcurrentHashMap<String, Bucket> concurrentHashMap = new ConcurrentHashMap<>();

    public boolean tryConsumeToken(String userSubject) {
        Bucket userBucket = concurrentHashMap.computeIfAbsent(userSubject, (user) ->
                Bucket.builder().addLimit(limit -> limit
                        .capacity(20)
                        .refillGreedy(30, Duration.ofMinutes(1))).build());
        return userBucket.tryConsume(1);
    }
}