package com.college.hallbooking.service;

import java.nio.charset.StandardCharsets;
import java.util.Set;

// Rules for a NEW password. People who already have an account can still log in with their old one.
public final class PasswordRules {

    public static final int MIN_LENGTH = 8;

    // BCrypt can only use 72 bytes. English letters are 1 byte each, Kannada and Hindi letters are 3.
    private static final int MAX_BYTES = 72;

    // Passwords that everybody tries first
    private static final Set<String> TOO_COMMON = Set.of(
            "password", "password1", "password12", "password123", "password@123", "passw0rd", "p@ssw0rd",
            "12345678", "123456789", "1234567890", "0123456789", "87654321", "987654321", "9876543210",
            "11223344", "12341234", "12344321", "1q2w3e4r", "1qaz2wsx", "qwertyui", "qwertyuiop", "qwerty12",
            "qwerty123", "asdfghjk", "asdfghjkl", "zxcvbnm1", "abcd1234", "abcd@1234", "abc12345", "abcdefgh",
            "a1b2c3d4", "iloveyou", "iloveyou1", "sunshine", "princess", "football", "cricket1", "welcome1",
            "welcome123", "welcome@123", "admin123", "admin@123", "admin1234", "administrator", "letmein1",
            "india123", "india@123", "india1234", "bidar123", "bidar@123", "krishna1", "krishna123", "ganesh123",
            "hallbooking", "hallbooking1", "changeme", "changeme1", "computer", "student1", "student123");

    private PasswordRules() {}

    // What is wrong with this password, or null if it is fine
    public static String problem(String password, String email) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "Password must be at least " + MIN_LENGTH + " characters";
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return "Password is too long. Please use a shorter one";
        }
        String p = password.toLowerCase();
        String mail = email == null ? "" : email.trim().toLowerCase();
        boolean oneLetter = p.chars().distinct().count() == 1;
        boolean isEmail = !mail.isEmpty() && (p.equals(mail) || p.equals(mail.split("@")[0]));
        if (oneLetter || isEmail || TOO_COMMON.contains(p)) {
            return "This password is too easy to guess. Please choose another one";
        }
        return null;
    }
}
