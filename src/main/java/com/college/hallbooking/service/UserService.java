package com.college.hallbooking.service;

import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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
        return userRepository.save(user);
    }

    // Reset a forgotten password after checking the email and phone number.
    // Admin accounts cannot be reset this way.
    public boolean resetPassword(String email, String phone, String newPassword) {
        Optional<User> found = userRepository.findByEmail(email.trim().toLowerCase());
        if (found.isEmpty()) {
            return false;
        }
        User user = found.get();
        if ("ADMIN".equals(user.getRole())) {
            return false;
        }
        String given = phone.replaceAll("\\D", "");
        if (!given.equals(user.getPhone())) {
            return false;
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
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

    // Change password after checking the current one
    public boolean changePassword(Long userId, String current, String newPassword) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null || !passwordEncoder.matches(current, user.getPassword())) {
            return false;
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return true;
    }

    public Optional<User> login(String email, String password) {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .filter(u -> passwordEncoder.matches(password, u.getPassword()));
    }
}