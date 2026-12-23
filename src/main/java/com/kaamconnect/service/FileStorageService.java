package com.kaamconnect.service;

import com.kaamconnect.exception.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Validates and safely stores uploaded worker profile photos using magic-byte verification,
 * MIME allowlisting, UUID filenames, and path-traversal checks.
 */
@Service
public class FileStorageService {

    private static final long MAX_FILE_BYTES = 2L * 1024 * 1024; // 2 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Map<String, String> EXT_BY_MIME = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private final Path uploadRoot;

    public FileStorageService(@Value("${kaamconnect.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directory", ex);
        }
    }

    public String storeProfilePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BusinessRuleException("Profile photo must be 2 MB or smaller.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessRuleException("Only JPG, PNG, and WebP images are allowed.");
        }
        if (!hasValidImageSignature(file, contentType.toLowerCase())) {
            throw new BusinessRuleException("Uploaded file content does not match a valid image format.");
        }

        String filename = "worker-" + UUID.randomUUID() + EXT_BY_MIME.get(contentType.toLowerCase());
        Path target = this.uploadRoot.resolve(filename).normalize();
        if (!target.startsWith(this.uploadRoot)) {
            throw new BusinessRuleException("Invalid upload path.");
        }

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + filename;
        } catch (IOException ex) {
            throw new BusinessRuleException("Failed to save uploaded photo. Please try again.");
        }
    }

    private boolean hasValidImageSignature(MultipartFile file, String mime) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(12);
            if (header.length < 4) return false;
            return switch (mime) {
                case "image/jpeg" -> (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                case "image/png" -> (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47;
                case "image/webp" -> header.length >= 12
                        && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                        && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
                default -> false;
            };
        } catch (IOException ex) {
            return false;
        }
    }
}
