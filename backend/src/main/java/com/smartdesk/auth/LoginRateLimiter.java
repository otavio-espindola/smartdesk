package com.smartdesk.auth;

import com.smartdesk.common.api.ApiException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(5);

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public void check(String email, String ip) {
        Deque<Instant> window = attempts.get(key(email, ip));
        if (window == null) {
            return;
        }
        prune(window);
        if (window.size() >= MAX_ATTEMPTS) {
            throw ApiException.tooManyRequests("Muitas tentativas de login. Aguarde alguns minutos e tente novamente.");
        }
    }

    public void fail(String email, String ip) {
        attempts.computeIfAbsent(key(email, ip), k -> new ArrayDeque<>())
                .addLast(Instant.now());
    }

    public void success(String email, String ip) {
        attempts.remove(key(email, ip));
    }

    private void prune(Deque<Instant> window) {
        Instant limit = Instant.now().minus(WINDOW);
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst().isBefore(limit)) {
                window.pollFirst();
            }
        }
    }

    private String key(String email, String ip) {
        return (email == null ? "" : email) + "|" + (ip == null ? "" : ip);
    }
}
