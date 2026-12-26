package com.college.hallbooking.service;

import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Tests the password rules, the one-time reset codes and changing a password, without a database
class PasswordAndResetTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);   // 4 = fast, only for tests
    private UserRepository users;
    private NotificationService notifications;
    private UserService service;
    private User asha;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        notifications = mock(NotificationService.class);
        service = new UserService(users, encoder, new ResetCodeService(), notifications);
        asha = new User();
        asha.setId(7L);
        asha.setName("Asha");
        asha.setEmail("asha@example.com");
        asha.setPhone("9000000000");
        asha.setPassword(encoder.encode("Old-Password-1"));
        when(users.findByEmail(anyString())).thenReturn(Optional.empty());
        when(users.findByEmail("asha@example.com")).thenReturn(Optional.of(asha));
        when(users.findById(7L)).thenReturn(Optional.of(asha));
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    // ---------- Rules for a new password ----------
    @Test
    void shortPasswordsAreRefused() {
        assertNotNull(PasswordRules.problem("Abc-123", "a@b.com"));
        assertNull(PasswordRules.problem("Abc-1234x", "a@b.com"));
    }

    @Test
    void easyPasswordsAreRefused() {
        assertNotNull(PasswordRules.problem("password123", "a@b.com"));
        assertNotNull(PasswordRules.problem("PASSWORD123", "a@b.com"));
        assertNotNull(PasswordRules.problem("aaaaaaaaaa", "a@b.com"));
        assertNotNull(PasswordRules.problem("veeresh.p", "veeresh.p@example.com"));
    }

    @Test
    void passwordsThatBcryptCannotReadAreRefused() {
        assertNull(PasswordRules.problem("ಮದುವೆಮಂಟಪಬೀದರ್", "a@b.com"));
        assertNotNull(PasswordRules.problem("ಮದುವೆಮಂಟಪಬೀದರ್".repeat(3), "a@b.com"));   // more than 72 bytes
    }

    // ---------- Reset with a one-time code ----------
    @Test
    void phoneNumberIsNoLongerEnough() {
        assertFalse(service.resetPassword("asha@example.com", "9000000000", "New-Password-2"));
        assertTrue(encoder.matches("Old-Password-1", asha.getPassword()));
    }

    @Test
    void codeWorksOnlyOnce() {
        String code = service.createResetCode("asha@example.com").orElseThrow().code();
        assertTrue(service.resetPassword("Asha@Example.com ", code.toLowerCase().replace("-", " "), "New-Password-2"));
        assertTrue(encoder.matches("New-Password-2", asha.getPassword()));
        assertFalse(service.resetPassword("asha@example.com", code, "Another-Password-3"));
        verify(notifications, times(1)).send(eq(7L), anyString(), anyString());
    }

    @Test
    void newCodeReplacesTheOldOne() {
        String first = service.createResetCode("asha@example.com").orElseThrow().code();
        String second = service.createResetCode("asha@example.com").orElseThrow().code();
        assertFalse(service.resetPassword("asha@example.com", first, "New-Password-2"));
        assertTrue(service.resetPassword("asha@example.com", second, "New-Password-2"));
    }

    @Test
    void noCodeForAdminsOrStrangers() {
        assertTrue(service.createResetCode("nobody@example.com").isEmpty());
        asha.setRole("ADMIN");
        assertTrue(service.createResetCode("asha@example.com").isEmpty());
        assertFalse(service.resetPassword("asha@example.com", "ABCDE-FGHJK", "New-Password-2"));
    }

    @Test
    void codesAreHardToGuess() {
        ResetCodeService codes = new ResetCodeService();
        String code = codes.create(1L);
        assertTrue(code.matches("[A-HJKMNP-Z2-9]{5}-[A-HJKMNP-Z2-9]{5}"), code);
        assertNotEquals(code, codes.create(1L));
        assertFalse(codes.use(2L, code));        // a code belongs to one customer
        assertFalse(codes.use(1L, null));
    }

    // ---------- Login and change password ----------
    @Test
    void loginNeedsTheRightPassword() {
        assertTrue(service.login(" ASHA@example.com", "Old-Password-1").isPresent());
        assertTrue(service.login("asha@example.com", "wrong").isEmpty());
        assertTrue(service.login("nobody@example.com", "wrong").isEmpty());
    }

    @Test
    void changingNeedsTheCurrentPassword() {
        assertTrue(service.changePassword(7L, "wrong", "New-Password-2").isEmpty());
        assertTrue(encoder.matches("Old-Password-1", asha.getPassword()));
        assertTrue(service.changePassword(7L, "Old-Password-1", "New-Password-2").isPresent());
        assertTrue(encoder.matches("New-Password-2", asha.getPassword()));
    }
}
