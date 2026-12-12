package com.college.hallbooking.controller;

import com.college.hallbooking.service.PhotoStorage;

import com.college.hallbooking.config.UploadConfig;
import com.college.hallbooking.model.Hall;
import com.college.hallbooking.model.HallPhoto;
import com.college.hallbooking.model.User;
import com.college.hallbooking.repository.HallPhotoRepository;
import com.college.hallbooking.repository.HallRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/admin/halls/{hallId}/photos")
public class AdminPhotoController {

    private static final int MAX_PHOTOS = 15;
    private static final int MAX_PANORAMAS = 3;
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private final HallRepository hallRepository;
    private final HallPhotoRepository photoRepository;
    private final PhotoStorage storage;

    public AdminPhotoController(HallRepository hallRepository, HallPhotoRepository photoRepository,
                                PhotoStorage storage) {
        this.hallRepository = hallRepository;
        this.photoRepository = photoRepository;
        this.storage = storage;
    }

    private boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && "ADMIN".equals(user.getRole());
    }

    @GetMapping
    public String page(@PathVariable("hallId") Long hallId, HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Hall hall = hallRepository.findById(hallId).orElse(null);
        if (hall == null) {
            return "redirect:/admin/halls";
        }
        model.addAttribute("hall", hall);
        model.addAttribute("photos", photoRepository.findByHallIdAndPanoramaOrderByIdAsc(hallId, false));
        model.addAttribute("panoramas", photoRepository.findByHallIdAndPanoramaOrderByIdAsc(hallId, true));
        return "admin-hall-photos";
    }

    // Upload one or more pictures
    @PostMapping
    public String upload(@PathVariable("hallId") Long hallId,
                         @RequestParam("files") List<MultipartFile> files,
                         @RequestParam(value = "kind", defaultValue = "photo") String kind,
                         HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        Hall hall = hallRepository.findById(hallId).orElse(null);
        if (hall == null) {
            return "redirect:/admin/halls";
        }
        String back = "redirect:/admin/halls/" + hallId + "/photos";
        boolean panorama = "360".equals(kind);
        long have = photoRepository.countByHallIdAndPanorama(hallId, panorama);
        int limit = panorama ? MAX_PANORAMAS : MAX_PHOTOS;

        int saved = 0;
        int skipped = 0;
        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                continue;
            }
            if (have + saved >= limit) {
                skipped++;
                continue;
            }
            if (file.getSize() > MAX_BYTES) {
                skipped++;
                continue;
            }
            try {
                String ext = imageType(file);
                if (ext == null) {
                    skipped++;
                    continue;
                }
                // Keep the picture in the database (it survives hosting restarts); big ones are shrunk first
                byte[] original = file.getBytes();
                byte[] data = storage.prepare(original, ext, panorama);
                if (data == null) {
                    skipped++;
                    continue;
                }
                String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
                storage.save(name, data, data != original);
                HallPhoto photo = new HallPhoto();
                photo.setHallId(hallId);
                photo.setFileName(name);
                photo.setPanorama(panorama);
                photoRepository.save(photo);
                saved++;

                // First normal photo becomes the cover if the hall has none
                if (!panorama && (hall.getImageUrl() == null || hall.getImageUrl().isBlank())) {
                    hall.setImageUrl(photo.getUrl());
                    hallRepository.save(hall);
                }
            } catch (IOException e) {
                skipped++;
            }
        }

        if (saved > 0) {
            ra.addFlashAttribute("successMessage", saved + (saved == 1 ? " picture" : " pictures") + " uploaded"
                    + (skipped > 0 ? ". " + skipped + " skipped (not JPG/PNG/WEBP, too big, or limit reached)" : ""));
        } else {
            ra.addFlashAttribute("errorMessage",
                    "Nothing uploaded. Use JPG, PNG or WEBP under 10 MB (WEBP under 5 MB) (max " + limit + (panorama ? " 360 photos)." : " photos)."));
        }
        return back;
    }

    // Use this photo on the hall cards
    @PostMapping("/{photoId}/cover")
    public String setCover(@PathVariable("hallId") Long hallId, @PathVariable("photoId") Long photoId,
                           HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        HallPhoto photo = photoRepository.findById(photoId).orElse(null);
        Hall hall = hallRepository.findById(hallId).orElse(null);
        if (photo != null && hall != null && photo.getHallId().equals(hallId) && !photo.isPanorama()) {
            hall.setImageUrl(photo.getUrl());
            hallRepository.save(hall);
            ra.addFlashAttribute("successMessage", "Cover photo changed");
        }
        return "redirect:/admin/halls/" + hallId + "/photos";
    }

    @PostMapping("/{photoId}/delete")
    public String delete(@PathVariable("hallId") Long hallId, @PathVariable("photoId") Long photoId,
                         HttpSession session, RedirectAttributes ra) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }
        HallPhoto photo = photoRepository.findById(photoId).orElse(null);
        if (photo == null || !photo.getHallId().equals(hallId)) {
            return "redirect:/admin/halls/" + hallId + "/photos";
        }
        photoRepository.delete(photo);
        storage.delete(photo.getFileName());
        try {
            Files.deleteIfExists(UploadConfig.HALL_PHOTOS.resolve(photo.getFileName()));
        } catch (IOException ignored) {
            // the picture is already removed from the website
        }

        // If it was the cover, use the next photo (or none)
        Hall hall = hallRepository.findById(hallId).orElse(null);
        if (hall != null && photo.getUrl().equals(hall.getImageUrl())) {
            List<HallPhoto> rest = photoRepository.findByHallIdAndPanoramaOrderByIdAsc(hallId, false);
            hall.setImageUrl(rest.isEmpty() ? null : rest.get(0).getUrl());
            hallRepository.save(hall);
        }
        ra.addFlashAttribute("successMessage", "Picture deleted");
        return "redirect:/admin/halls/" + hallId + "/photos";
    }

    // Check the file really is a picture by reading its first bytes
    private String imageType(MultipartFile file) throws IOException {
        byte[] head = new byte[12];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.readNBytes(head, 0, head.length);
        }
        if (read >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (read >= 4 && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G') {
            return "png";
        }
        if (read >= 12 && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
