package com.stargym.service;

import com.stargym.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;

/**
 * Local-disk storage for development. In production swap this class for S3 (same methods).
 * Security: we never use the uploaded file name, we check the real file signature (magic bytes),
 * and we generate our own random name.
 */
@Service
public class FileStorageService {
    private final Path root;

    public FileStorageService(@Value("${app.upload-dir}") String dir) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public record StoredImage(String fileName, String contentType) {}

    public String saveImage(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException(HttpStatus.BAD_REQUEST, "Please choose an image file");
        if (file.getSize() > 2 * 1024 * 1024) throw new BusinessException(HttpStatus.PAYLOAD_TOO_LARGE, "Image must be 2 MB or smaller");
        try {
            byte[] head = new byte[12];
            try (InputStream in = file.getInputStream()) {
                if (in.read(head) < 12) throw new BusinessException(HttpStatus.BAD_REQUEST, "Invalid image file");
            }
            String ext = detectExtension(head);
            if (ext == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "Only PNG, JPG or WEBP images are allowed");
            String name = UUID.randomUUID() + "." + ext;
            Path target = root.resolve(name).normalize();
            if (!target.startsWith(root)) throw new BusinessException(HttpStatus.BAD_REQUEST, "Invalid file name");
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return name;
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store the file");
        }
    }

    public byte[] read(String fileName) {
        try {
            Path p = root.resolve(fileName).normalize();
            if (!p.startsWith(root) || !Files.exists(p)) throw new BusinessException(HttpStatus.NOT_FOUND, "File not found");
            return Files.readAllBytes(p);
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the file");
        }
    }

    public void deleteQuietly(String fileName) {
        try {
            if (fileName == null) return;
            Path p = root.resolve(fileName).normalize();
            if (p.startsWith(root)) Files.deleteIfExists(p);
        } catch (IOException ignored) { }
    }

    public static String contentTypeOf(String fileName) {
        String f = fileName.toLowerCase();
        if (f.endsWith(".png")) return "image/png";
        if (f.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    private String detectExtension(byte[] h) {
        if ((h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') return "png";
        if ((h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return "jpg";
        if (Arrays.equals(Arrays.copyOfRange(h, 0, 4), new byte[]{'R', 'I', 'F', 'F'})
                && Arrays.equals(Arrays.copyOfRange(h, 8, 12), new byte[]{'W', 'E', 'B', 'P'})) return "webp";
        return null;
    }
}
