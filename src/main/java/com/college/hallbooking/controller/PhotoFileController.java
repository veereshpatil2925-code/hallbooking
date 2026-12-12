package com.college.hallbooking.controller;

import com.college.hallbooking.config.UploadConfig;
import com.college.hallbooking.model.PhotoFile;
import com.college.hallbooking.service.PhotoStorage;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

// Sends a hall picture: from the database first, or from the uploads folder for older pictures.
// The web address stays the same as before: /uploads/halls/<file name>
@RestController
public class PhotoFileController {

    private final PhotoStorage storage;

    public PhotoFileController(PhotoStorage storage) {
        this.storage = storage;
    }

    @GetMapping("/uploads/halls/{name:.+}")
    public ResponseEntity<byte[]> photo(@PathVariable("name") String name) throws IOException {
        // Only plain file names like "abc123.jpg" (no folders)
        if (!name.matches("[A-Za-z0-9._-]{1,100}") || name.contains("..")) {
            return ResponseEntity.notFound().build();
        }
        // Each picture has a unique name and never changes, so browsers may keep it for a week
        CacheControl cache = CacheControl.maxAge(Duration.ofDays(7)).cachePublic();

        Optional<PhotoFile> stored = storage.find(name);
        if (stored.isPresent() && stored.get().getData() != null) {
            return ResponseEntity.ok().cacheControl(cache)
                    .contentType(MediaType.parseMediaType(stored.get().getContentType()))
                    .body(stored.get().getData());
        }
        Path file = UploadConfig.HALL_PHOTOS.resolve(name).normalize();
        if (file.startsWith(UploadConfig.HALL_PHOTOS) && Files.isRegularFile(file)) {
            return ResponseEntity.ok().cacheControl(cache)
                    .contentType(MediaType.parseMediaType(PhotoStorage.contentType(name)))
                    .body(Files.readAllBytes(file));
        }
        return ResponseEntity.notFound().build();
    }
}
