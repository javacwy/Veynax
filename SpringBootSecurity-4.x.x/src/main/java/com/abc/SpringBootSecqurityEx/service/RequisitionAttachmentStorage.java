package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.util.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/**
 * Stores requisition attachments on the server filesystem.
 *
 * Client filenames are never used as paths: files are stored under random
 * UUID names inside the configured root directory, and every resolved path
 * is verified to stay inside that root.
 */
@Component
public class RequisitionAttachmentStorage {

    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", "pdf",
            "image/png", "png",
            "image/jpeg", "jpg"
    );

    private final Path root;
    private final long maxBytes;

    public RequisitionAttachmentStorage(
            @Value("${app.requisition.attachments-dir}") String directory,
            @Value("${app.requisition.attachment-max-bytes}") long maxBytes) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    public long maxBytes() {
        return maxBytes;
    }

    public StoredAttachment store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Attachment file is empty");
        }
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException(
                    "Attachment exceeds the maximum size of " + maxBytes + " bytes");
        }
        String contentType = file.getContentType();
        String extension = contentType == null ? null : ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new IllegalArgumentException(
                    "Unsupported attachment type. Allowed: PDF, PNG, JPEG");
        }
        String storedName = UUID.randomUUID() + "." + extension;
        Path target = resolveSafe(storedName);
        try {
            Files.createDirectories(root);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not store attachment", exception);
        }
        return new StoredAttachment(
                sanitizeOriginalName(file.getOriginalFilename()),
                storedName, contentType, file.getSize());
    }

    public Resource load(String storedName) {
        Path path = resolveSafe(storedName);
        if (!Files.isRegularFile(path)) {
            throw new NotFoundException("Attachment file not found");
        }
        return new FileSystemResource(path);
    }

    public void delete(String storedName) {
        try {
            Files.deleteIfExists(resolveSafe(storedName));
        } catch (IOException ignored) {
            // The database record is removed regardless; a stale file is harmless.
        }
    }

    private Path resolveSafe(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid attachment path");
        }
        return path;
    }

    private static String sanitizeOriginalName(String name) {
        String cleaned = name == null ? "attachment" : Path.of(name).getFileName().toString();
        cleaned = cleaned.replaceAll("[\\r\\n]", "_").trim();
        if (cleaned.isEmpty()) {
            cleaned = "attachment";
        }
        return cleaned.length() > 255 ? cleaned.substring(0, 255) : cleaned;
    }

    public record StoredAttachment(
            String originalName, String storedName, String contentType, long size) {}
}
