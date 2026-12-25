package com.amit.aiassistant.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitServiceTest {
    @Test
    void blocksRequestsAfterConfiguredCapacity() {
        RateLimitService limiter = new RateLimitService(1);
        limiter.acquire("alice", "chat");
        assertThatThrownBy(() -> limiter.acquire("alice", "chat"))
                .isInstanceOf(RateLimitService.RateLimitExceededException.class);
    }

    @Test
    void isolatesPrincipalsAndOperations() {
        RateLimitService limiter = new RateLimitService(1);
        limiter.acquire("alice", "chat");
        limiter.acquire("bob", "chat");
        limiter.acquire("alice", "plan");
    }
}
