package com.college.hallbooking.config;

import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.HallRepository;
import com.college.hallbooking.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final HallRepository hallRepository;
    private final PasswordEncoder passwordEncoder;

    // Read from secrets.properties (ADMIN_INITIAL_PASSWORD); used only when the admin account is missing
    @Value("${admin.initial-password:}")
    private String initialAdminPassword;

    // Also from settings, so no private email or phone number is written in the code
    @Value("${admin.email:admin@hall.com}")
    private String adminEmail;

    @Value("${admin.phone:0000000000}")
    private String adminPhone;

    public DataInitializer(UserRepository userRepository,
                           HallRepository hallRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.hallRepository = hallRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.findByRole("ADMIN").isEmpty() && !userRepository.existsByEmail(adminEmail.trim().toLowerCase())) {
            User admin = new User();
            admin.setName("Admin");
            admin.setEmail(adminEmail.trim().toLowerCase());
            String password = initialAdminPassword;
            if (password == null || password.isBlank()) {
                // No password set in secrets.properties: make a random one and show it once in the log
                password = java.util.UUID.randomUUID().toString().substring(0, 12);
                System.out.println("==== Admin account created. Temporary password: " + password
                        + "  (log in and change it on the Profile page) ====");
            }
            admin.setPassword(passwordEncoder.encode(password));
            admin.setPhone(adminPhone.trim());
            admin.setRole("ADMIN");
            userRepository.save(admin);
        }

        if (hallRepository.count() == 0) {
            hallRepository.save(makeHall("Royal Palace Hall", 500, 75000, "City Centre",
                    "Grand air-conditioned hall with stage, dining area and parking for 100 cars."));
            hallRepository.save(makeHall("Lotus Garden", 300, 45000, "Lake View Road",
                    "Open garden venue, perfect for weddings and receptions."));
            hallRepository.save(makeHall("Sunrise Banquet", 150, 25000, "Main Road",
                    "Compact banquet hall for birthdays, engagements and small functions."));
            hallRepository.save(makeHall("Crystal Conference Hall", 200, 30000, "Business Park",
                    "Modern hall with projector, sound system and Wi-Fi for corporate events."));
        }
    }

    private Hall makeHall(String name, int capacity, double price, String location, String description) {
        Hall hall = new Hall();
        hall.setName(name);
        hall.setCapacity(capacity);
        hall.setPricePerDay(java.math.BigDecimal.valueOf(price));
        hall.setLocation(location);
        hall.setDescription(description);
        return hall;
    }
}