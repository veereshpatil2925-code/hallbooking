package com.college.hallbooking.service;

import com.college.hallbooking.config.UploadConfig;
import com.college.hallbooking.model.HallPhoto;
import com.college.hallbooking.model.PhotoFile;
import com.college.hallbooking.repository.HallPhotoRepository;
import com.college.hallbooking.repository.PhotoFileRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

// Saves hall pictures in the database so they survive restarts of the free hosting.
@Service
public class PhotoStorage {

    // One database row must stay small (TiDB allows about 6 MB), so big pictures are shrunk first
    public static final int MAX_STORED_BYTES = 5 * 1024 * 1024;

    private final PhotoFileRepository fileRepository;
    private final HallPhotoRepository photoRepository;

    public PhotoStorage(PhotoFileRepository fileRepository, HallPhotoRepository photoRepository) {
        this.fileRepository = fileRepository;
        this.photoRepository = photoRepository;
    }

    public static String contentType(String fileName) {
        String n = fileName.toLowerCase();
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    // Returns the bytes to keep (shrunk if needed), or null if the picture is too big to keep
    public byte[] prepare(byte[] original, String ext, boolean panorama) throws IOException {
        if (original.length <= MAX_STORED_BYTES) {
            return original;
        }
        if ("webp".equals(ext)) {
            return null; // Java cannot shrink WEBP pictures; the admin is asked for a smaller file
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(original));
        if (image == null) {
            return null;
        }
        int maxSide = panorama ? 6000 : 2400;
        for (float quality : new float[]{0.85f, 0.75f, 0.65f}) {
            byte[] out = toJpeg(scale(image, maxSide), quality);
            if (out.length <= MAX_STORED_BYTES) {
                return out;
            }
            maxSide = (int) (maxSide * 0.8);
        }
        return null;
    }

    private static BufferedImage scale(BufferedImage src, int maxSide) {
        int w = src.getWidth(), h = src.getHeight();
        double ratio = Math.min(1.0, (double) maxSide / Math.max(w, h));
        int nw = Math.max(1, (int) Math.round(w * ratio)), nh = Math.max(1, (int) Math.round(h * ratio));
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, nw, nh, java.awt.Color.WHITE, null);
        g.dispose();
        return out;
    }

    private static byte[] toJpeg(BufferedImage image, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(out);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    // shrunk = true when prepare() turned the picture into a smaller JPEG
    public void save(String fileName, byte[] data, boolean shrunk) {
        fileRepository.save(new PhotoFile(fileName, shrunk ? "image/jpeg" : contentType(fileName), data));
    }

    public Optional<PhotoFile> find(String fileName) {
        return fileRepository.findById(fileName);
    }

    public void delete(String fileName) {
        if (fileRepository.existsById(fileName)) {
            fileRepository.deleteById(fileName);
        }
    }

    // When the app starts: copy any photo that is still only on disk into the database
    @EventListener(ApplicationReadyEvent.class)
    public void copyDiskPhotosIntoDatabase() {
        for (HallPhoto photo : photoRepository.findAll()) {
            String name = photo.getFileName();
            if (name == null || fileRepository.existsById(name)) {
                continue;
            }
            Path file = UploadConfig.HALL_PHOTOS.resolve(name);
            try {
                if (Files.isRegularFile(file)) {
                    String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase();
                    byte[] original = Files.readAllBytes(file);
                    byte[] data = prepare(original, ext, photo.isPanorama());
                    if (data != null) {
                        save(name, data, data != original);
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // skip this picture; the rest still get copied
            }
        }
    }
}
