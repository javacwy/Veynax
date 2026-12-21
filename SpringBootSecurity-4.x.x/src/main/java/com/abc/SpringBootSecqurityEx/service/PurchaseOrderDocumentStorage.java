package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.util.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Filesystem storage for generated purchase order PDFs.
 *
 * Files are written under server-generated names inside a configured root;
 * every resolved path is verified to stay inside that root.
 */
@Component
public class PurchaseOrderDocumentStorage {
    private final Path root;

    public PurchaseOrderDocumentStorage(
            @Value("${app.purchase-order.documents-dir}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    public void store(String storedName, byte[] content) {
        Path target = resolveSafe(storedName);
        try {
            Files.createDirectories(root);
            Files.write(target, content);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not store purchase order document", exception);
        }
    }

    public Resource load(String storedName) {
        Path path = resolveSafe(storedName);
        if (!Files.isRegularFile(path)) {
            throw new NotFoundException("Purchase order document file not found");
        }
        return new FileSystemResource(path);
    }

    public void delete(String storedName) {
        try {
            Files.deleteIfExists(resolveSafe(storedName));
        } catch (IOException ignored) {
            // A stale file is harmless; the metadata row is authoritative.
        }
    }

    private Path resolveSafe(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid document path");
        }
        return path;
    }
}
