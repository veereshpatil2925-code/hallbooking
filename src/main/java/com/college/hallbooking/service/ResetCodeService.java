package com.college.hallbooking.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// One-time codes for customers who forgot their password.
// The admin makes a code, calls the customer on the phone number in their account and reads it out.
// Only a fingerprint (SHA-256) of the code is kept, and only in memory for 30 minutes.
@Service
public class ResetCodeService {

    public static final Duration VALID_FOR = Duration.ofMinutes(30);

    // No 0/O and no 1/I/L, because the code is read out on the phone
    private static final String LETTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 10;

    private record SavedCode(byte[] fingerprint, Instant validUntil) {}

    private final SecureRandom random = new SecureRandom();
    private final Map<Long, SavedCode> codes = new ConcurrentHashMap<>();

    // Makes a new code. An older code for the same customer stops working.
    public String create(Long userId) {
        codes.values().removeIf(c -> Instant.now().isAfter(c.validUntil()));
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < LENGTH; i++) {
            code.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        codes.put(userId, new SavedCode(fingerprint(code.toString()), Instant.now().plus(VALID_FOR)));
        return code.insert(LENGTH / 2, '-').toString();      // easier to read out: ABCDE-FGHJK
    }

    // True once, for the right code that has not expired
    public boolean use(Long userId, String given) {
        SavedCode saved = codes.get(userId);
        if (saved == null || given == null || Instant.now().isAfter(saved.validUntil())) {
            return false;
        }
        String clean = given.replaceAll("[\\s-]", "").toUpperCase();
        return MessageDigest.isEqual(saved.fingerprint(), fingerprint(clean))
                && codes.remove(userId, saved);              // removed, so it cannot be used again
    }

    private static byte[] fingerprint(String code) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);              // every Java has SHA-256
        }
    }
}
