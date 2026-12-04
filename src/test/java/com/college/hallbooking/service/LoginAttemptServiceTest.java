package com.college.hallbooking.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAttemptServiceTest {

    @Test
    void fourWrongTriesAreStillAllowed() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 4; i++) {
            attempts.failed("login", "a@b.com", "1.1.1.1");
        }
        assertEquals(0, attempts.minutesBlocked("login", "a@b.com", "1.1.1.1"));
    }

    @Test
    void fiveWrongTriesBlockTheAccount() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 5; i++) {
            attempts.failed("login", "a@b.com", "1.1.1.1");
        }
        assertTrue(attempts.minutesBlocked("login", "a@b.com", "1.1.1.1") > 0);
    }

    @Test
    void otherAccountsAreNotBlocked() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 5; i++) {
            attempts.failed("login", "a@b.com", "1.1.1.1");
        }
        assertEquals(0, attempts.minutesBlocked("login", "other@b.com", "2.2.2.2"));
    }

    @Test
    void correctLoginClearsTheCount() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 4; i++) {
            attempts.failed("login", "a@b.com", "1.1.1.1");
        }
        attempts.succeeded("login", "a@b.com");
        attempts.failed("login", "a@b.com", "1.1.1.1");
        assertEquals(0, attempts.minutesBlocked("login", "a@b.com", "1.1.1.1"));
    }
}
