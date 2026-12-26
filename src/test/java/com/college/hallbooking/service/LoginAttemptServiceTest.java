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
        attempts.succeeded("login", "a@b.com", "1.1.1.1");
        attempts.failed("login", "a@b.com", "1.1.1.1");
        assertEquals(0, attempts.minutesBlocked("login", "a@b.com", "1.1.1.1"));
    }

    // ---------- Security fixes ----------

    @Test
    void aStrangerCannotLockTheRealOwnerOut() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 5; i++) {
            attempts.failed("login", "admin@hall.com", "6.6.6.6");
        }
        assertTrue(attempts.minutesBlocked("login", "admin@hall.com", "6.6.6.6") > 0);   // the stranger waits
        assertEquals(0, attempts.minutesBlocked("login", "admin@hall.com", "1.1.1.1"));  // the owner does not
    }

    @Test
    void manyDevicesTogetherAreStoppedToo() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 50; i++) {
            attempts.failed("login", "a@b.com", "10.0.0." + i);
        }
        assertTrue(attempts.minutesBlocked("login", "a@b.com", "1.1.1.1") > 0);
    }

    @Test
    void oneDeviceCannotTryManyAccounts() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 20; i++) {
            attempts.failed("login", "user" + i + "@b.com", "6.6.6.6");
        }
        assertTrue(attempts.minutesBlocked("login", "someone@b.com", "6.6.6.6") > 0);
    }

    @Test
    void correctLoginsDoNotUseUpTheDeviceLimit() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 100; i++) {                       // a whole class on the same college Wi-Fi
            attempts.failed("login", "student" + i + "@b.com", "2.2.2.2");
            attempts.succeeded("login", "student" + i + "@b.com", "2.2.2.2");
        }
        assertEquals(0, attempts.minutesBlocked("login", "student1@b.com", "2.2.2.2"));
        assertEquals(0, attempts.size());                     // and nothing is left in the memory
    }

    @Test
    void addressesOfTheSamePhoneCountAsOneDevice() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 1; i <= 5; i++) {
            attempts.failed("login", "a@b.com", "2001:db8:1:2::" + i);
        }
        assertTrue(attempts.minutesBlocked("login", "a@b.com", "2001:db8:1:2::99") > 0);
        assertEquals(0, attempts.minutesBlocked("login", "a@b.com", "2001:db8:1:3::1"));
    }

    @Test
    void askingDoesNotFillTheMemory() {
        LoginAttemptService attempts = new LoginAttemptService();
        for (int i = 0; i < 1000; i++) {
            attempts.minutesBlocked("login", "nobody" + i, "9.9.9." + i);
        }
        assertEquals(0, attempts.size());
    }
}
