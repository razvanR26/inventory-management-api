package com.inventory.security.ratelimit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class UserRateLimitTest {

    private final UserRateLimit userRateLimit = new UserRateLimit();
    private final String userSubject = "test";

    @Test
    public void rateLimitReached() {
        for(int i = 1; i <= 20; i++) {
            assertTrue(userRateLimit.tryConsumeToken(userSubject));
        }
        assertFalse(userRateLimit.tryConsumeToken(userSubject));
    }

    @Test
    public void rateLimitDifferentUsers() {
        for(int i = 1; i <= 20; i++) {
            assertTrue(userRateLimit.tryConsumeToken(userSubject));
        }
        assertTrue(userRateLimit.tryConsumeToken("different"));
    }
}