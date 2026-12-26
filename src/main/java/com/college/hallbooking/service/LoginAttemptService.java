package com.college.hallbooking.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Counts wrong tries (login, reset codes, coupon codes...) and makes people wait after too many.
//   One device on one account: 5 tries in 15 minutes
//   One device in total:      20 tries in 15 minutes
//   One account in total:     50 tries in 15 minutes, from all devices together
// So a stranger who types wrong passwords locks only their own device, not the real owner.
@Service
public class LoginAttemptService {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_PER_ACCOUNT_AND_DEVICE = 5;
    private static final int MAX_PER_DEVICE = 20;
    private static final int MAX_PER_ACCOUNT = 50;

    // Limits for things that have no account (see minutesBlocked(kind, device, max))
    public static final int MAX_COUPON_TRIES = 40;
    public static final int MAX_NEW_ACCOUNTS = 20;

    private final Map<String, Deque<Instant>> tries = new ConcurrentHashMap<>();

    // ---------- Login and password reset ----------

    // Minutes this account/device must wait (0 = allowed)
    public long minutesBlocked(String kind, String account, String device) {
        return Math.max(minutesLeft(bothKey(kind, account, device), MAX_PER_ACCOUNT_AND_DEVICE),
                Math.max(minutesLeft(deviceKey(kind, device), MAX_PER_DEVICE),
                        minutesLeft(accountKey(kind, account), MAX_PER_ACCOUNT)));
    }

    // Count a try. Call this BEFORE checking the password, so that many tries sent
    // at the same moment are all counted. A correct password takes it back (succeeded).
    public void failed(String kind, String account, String device) {
        add(bothKey(kind, account, device));
        add(deviceKey(kind, device));
        add(accountKey(kind, account));
    }

    public void succeeded(String kind, String account, String device) {
        tries.remove(bothKey(kind, account, device));
        takeBackOne(deviceKey(kind, device));
        takeBackOne(accountKey(kind, account));
    }

    // ---------- Coupon codes and new accounts: a simple limit per device ----------

    public long minutesBlocked(String kind, String device, int max) {
        return minutesLeft(deviceKey(kind, device), max);
    }

    public void count(String kind, String device) {
        add(deviceKey(kind, device));
    }

    // ---------- Helpers ----------

    private static String bothKey(String kind, String account, String device) {
        return kind + ":both:" + deviceName(device) + ":" + account;
    }

    private static String deviceKey(String kind, String device) {
        return kind + ":device:" + deviceName(device);
    }

    private static String accountKey(String kind, String account) {
        return kind + ":account:" + account;
    }

    // A phone can use millions of IPv6 addresses, but they all start the same way.
    // So for IPv6 only the first half of the address is used as the name of the device.
    static String deviceName(String address) {
        if (address == null || address.indexOf(':') < 0) {
            return address;
        }
        try {
            byte[] b = InetAddress.getByName(address).getAddress();
            if (b.length != 16) {
                return address;
            }
            StringBuilder half = new StringBuilder("v6-");
            for (int i = 0; i < 8; i++) {
                half.append(String.format("%02x", b[i]));
            }
            return half.toString();
        } catch (UnknownHostException e) {
            return address;
        }
    }

    private static void dropOld(Deque<Instant> list) {
        Instant cutoff = Instant.now().minus(WINDOW);
        while (!list.isEmpty() && list.peekFirst().isBefore(cutoff)) {
            list.pollFirst();
        }
    }

    // compute() handles one key at a time, so two requests can never change the same list together
    private void add(String key) {
        tries.compute(key, (k, list) -> {
            Deque<Instant> now = list == null ? new ArrayDeque<>() : list;
            dropOld(now);
            now.addLast(Instant.now());
            return now;
        });
    }

    private void takeBackOne(String key) {
        tries.computeIfPresent(key, (k, list) -> {
            list.pollLast();
            return list.isEmpty() ? null : list;
        });
    }

    private long minutesLeft(String key, int max) {
        long[] minutes = {0};
        tries.computeIfPresent(key, (k, list) -> {
            dropOld(list);
            if (list.size() >= max) {
                Duration left = Duration.between(Instant.now(), list.peekFirst().plus(WINDOW));
                minutes[0] = Math.max(1, (left.toSeconds() + 59) / 60);
            }
            return list.isEmpty() ? null : list;
        });
        return minutes[0];
    }

    // Every 15 minutes: forget everything older than the window, so the memory never fills up
    @Scheduled(fixedDelay = 900_000, initialDelay = 900_000)
    public void forgetOldTries() {
        for (String key : tries.keySet()) {
            tries.computeIfPresent(key, (k, list) -> {
                dropOld(list);
                return list.isEmpty() ? null : list;
            });
        }
    }

    int size() {
        return tries.size();
    }
}
