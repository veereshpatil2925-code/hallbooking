package com.college.hallbooking.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Counts wrong logins / password resets and blocks for 15 minutes after too many
@Service
public class LoginAttemptService {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_PER_ACCOUNT = 5;
    private static final int MAX_PER_DEVICE = 20;

    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    private Deque<Instant> recent(String key) {
        Deque<Instant> list = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant cutoff = Instant.now().minus(WINDOW);
        synchronized (list) {
            while (!list.isEmpty() && list.peekFirst().isBefore(cutoff)) {
                list.pollFirst();
            }
        }
        return list;
    }

    private long minutesLeft(String key, int max) {
        Deque<Instant> list = recent(key);
        synchronized (list) {
            if (list.size() < max) {
                return 0;
            }
            Duration left = Duration.between(Instant.now(), list.peekFirst().plus(WINDOW));
            return Math.max(1, (left.toSeconds() + 59) / 60);
        }
    }

    // Minutes this account/device must wait (0 = allowed)
    public long minutesBlocked(String kind, String account, String device) {
        return Math.max(minutesLeft(kind + ":account:" + account, MAX_PER_ACCOUNT),
                        minutesLeft(kind + ":device:" + device, MAX_PER_DEVICE));
    }

    public void failed(String kind, String account, String device) {
        for (String key : new String[]{kind + ":account:" + account, kind + ":device:" + device}) {
            Deque<Instant> list = recent(key);
            synchronized (list) {
                list.addLast(Instant.now());
            }
        }
    }

    public void succeeded(String kind, String account) {
        failures.remove(kind + ":account:" + account);
    }
}
