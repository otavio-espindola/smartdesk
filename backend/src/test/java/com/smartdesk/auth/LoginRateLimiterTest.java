package com.smartdesk.auth;

import com.smartdesk.common.api.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginRateLimiterTest {

    private final MutableClock clock = new MutableClock();
    private final LoginRateLimiter limiter = new LoginRateLimiter(clock);

    @Test
    void blocksAfterFiveFailuresPerAccountAndIp() {
        for (int i = 0; i < 5; i++) {
            limiter.check("ana@teste.dev", "10.0.0.2");
            limiter.fail("ana@teste.dev", "10.0.0.2");
        }

        ApiException ex = assertThrows(ApiException.class,
                () -> limiter.check("ana@teste.dev", "10.0.0.2"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatus());
    }

    @Test
    void permitsAgainAfterWindowExpires() {
        for (int i = 0; i < 5; i++) {
            limiter.fail("ana@teste.dev", "10.0.0.3");
        }
        clock.advance(java.time.Duration.ofMinutes(6));

        assertDoesNotThrow(() -> limiter.check("ana@teste.dev", "10.0.0.3"));
    }

    @Test
    void successClearsAccountFailures() {
        limiter.fail("ana@teste.dev", "10.0.0.4");
        limiter.fail("ana@teste.dev", "10.0.0.4");
        limiter.success("ana@teste.dev", "10.0.0.4");

        assertDoesNotThrow(() -> {
            limiter.check("ana@teste.dev", "10.0.0.4");
            for (int i = 0; i < 5; i++) {
                limiter.fail("ana@teste.dev", "10.0.0.4");
            }
        });
    }

    private static class MutableClock extends Clock {
        private Instant instant = Instant.parse("2026-01-01T10:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }

        void advance(java.time.Duration duration) {
            instant = instant.plus(duration);
        }
    }
}
