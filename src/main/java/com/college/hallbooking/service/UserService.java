package com.college.hallbooking.service;

import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ResetCodeService resetCodes;
    private final NotificationService notificationService;

    // Checked when nobody has the typed email, so a wrong email takes as long as a wrong password.
    // Otherwise the waiting time would tell strangers which emails have an account.
    private final String nobodysPassword;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       ResetCodeService resetCodes, NotificationService notificationService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.resetCodes = resetCodes;
        this.notificationService = notificationService;
        this.nobodysPassword = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public User register(User user) {
        String email = user.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new IllegalStateException("This email is already registered");
        }
        user.setId(null);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("USER");
        try {
            return userRepository.save(user);
        } catch (DataIntegrityViolationException e) {        // two people used the same email at the same moment
            throw new IllegalStateException("This email is already registered");
        }
    }

    // ---------- Forgotten password ----------
    // Knowing somebody's email and phone number is not enough to change their password.
    // The admin makes a one-time code and reads it out on the customer's own phone number.

    // Admin: make a code for a customer. Empty if there is no such customer.
    public record ResetCode(User customer, String code) {}

    public Optional<ResetCode> createResetCode(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .filter(u -> !"ADMIN".equals(u.getRole()))   // admin accounts cannot be reset this way
                .map(u -> new ResetCode(u, resetCodes.create(u.getId())));
    }

    // Customer: use the code to set a new password. The code works only once.
    public boolean resetPassword(String email, String code, String newPassword) {
        User user = userRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
        if (user == null || "ADMIN".equals(user.getRole()) || !resetCodes.use(user.getId(), code)) {
            return false;
        }
        savePassword(user, newPassword);
        return true;
    }

    // Change name and phone
    public User updateProfile(Long userId, String name, String phone) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setName(name);
        user.setPhone(phone);
        return userRepository.save(user);
    }

    // Change password after checking the current one. Gives back the changed user, or empty if it was wrong.
    // (The caller puts this user in the session: every other device is logged out, see SecurityConfig.)
    public Optional<User> changePassword(Long userId, String current, String newPassword) {
        return userRepository.findById(userId)
                .filter(u -> passwordEncoder.matches(current, u.getPassword()))
                .map(u -> savePassword(u, newPassword));
    }

    private User savePassword(User user, String newPassword) {
        user.setPassword(passwordEncoder.encode(newPassword));
        User saved = userRepository.save(user);
        notificationService.send(user.getId(),
                "Your password was changed. If this was not you, please tell the hall office at once.", "/profile");
        return saved;
    }

    public Optional<User> login(String email, String password) {
        Optional<User> found = userRepository.findByEmail(email.trim().toLowerCase());
        boolean correct = passwordEncoder.matches(password, found.map(User::getPassword).orElse(nobodysPassword));
        return correct ? found : Optional.empty();
    }
}
