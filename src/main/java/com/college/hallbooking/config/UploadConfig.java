package com.college.hallbooking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class UploadConfig implements WebMvcConfigurer {

    // Photos are saved in the "uploads" folder inside the project folder
    public static final Path UPLOAD_ROOT = Paths.get("uploads").toAbsolutePath().normalize();
    public static final Path HALL_PHOTOS = UPLOAD_ROOT.resolve("halls");

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        try {
            Files.createDirectories(HALL_PHOTOS);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create the uploads folder", e);
        }
        String location = UPLOAD_ROOT.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        // http://localhost:8080/uploads/halls/abc.jpg  ->  uploads/halls/abc.jpg
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
