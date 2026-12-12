package com.smartdesk.auth;

import com.smartdesk.common.api.ApiException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LoginRateLimiter {

    private static final int MAX_ACCOUNT_ATTEMPTS = 5;
    private static final int MAX_IP_ATTEMPTS = 30;
    private static final Duration WINDOW = Duration.ofMinutes(5);

    private final Map<String, Deque<Instant>> accountAttempts = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipAttempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginRateLimiter() {
        this(Clock.systemUTC());
    }

    public LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void check(String email, String ip) {
        pruneExpired();
        String accountKey = accountKey(email, ip);
        if (size(accountKey, accountAttempts) >= MAX_ACCOUNT_ATTEMPTS) {
            throw tooManyAttempts();
        }
        if (size(ipKey(ip), ipAttempts) >= MAX_IP_ATTEMPTS) {
            throw tooManyAttempts();
        }
    }

    public void fail(String email, String ip) {
        record(accountKey(email, ip), accountAttempts);
        record(ipKey(ip), ipAttempts);
        pruneExpired();
    }

    public void success(String email, String ip) {
        accountAttempts.remove(accountKey(email, ip));
    }

    private void record(String key, Map<String, Deque<Instant>> buckets) {
        Deque<Instant> window = buckets.computeIfAbsent(key, ignored -> new ArrayDeque<>(MAX_IP_ATTEMPTS));
        synchronized (window) {
            window.addLast(clock.instant());
        }
    }

    private int size(String key, Map<String, Deque<Instant>> buckets) {
        Deque<Instant> window = buckets.get(key);
        if (window == null) {
            return 0;
        }
        synchronized (window) {
            prune(window);
            return window.size();
        }
    }

    private void pruneExpired() {
        accountAttempts.entrySet().removeIf(entry -> size(entry.getKey(), accountAttempts) == 0);
        ipAttempts.entrySet().removeIf(entry -> size(entry.getKey(), ipAttempts) == 0);
    }

    private void prune(Deque<Instant> window) {
        Instant limit = clock.instant().minus(WINDOW);
        synchronized (window) {
            Iterator<Instant> iterator = window.iterator();
            while (iterator.hasNext() && iterator.next().isBefore(limit)) {
                iterator.remove();
            }
        }
    }

    private ApiException tooManyAttempts() {
        return ApiException.tooManyRequests("Muitas tentativas de login. Aguarde alguns minutos e tente novamente.");
    }

    private String accountKey(String email, String ip) {
        return normalize(email) + "|" + normalize(ip);
    }

    private String ipKey(String ip) {
        return normalize(ip);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
