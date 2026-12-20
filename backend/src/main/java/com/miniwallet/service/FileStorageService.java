package com.miniwallet.service;

import com.miniwallet.exception.BadRequestException;
import com.miniwallet.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "svg");
    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload.dir:uploads/receipts}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize receipt upload directory", ex);
        }
    }

    public String storeReceiptImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Transaction receipt photo is required");
        }

        // TODO: SECURITY - Inspect file magic bytes, strip EXIF metadata, and scan for malware before storage
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension) || "svg".equals(extension)) {
            String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
            if (!contentType.startsWith("image/") || contentType.contains("svg")) {
                throw new BadRequestException("Receipt photo must be a PNG, JPG, JPEG, or WEBP image");
            }
            if (extension.isEmpty() || "svg".equals(extension)) {
                extension = contentType.contains("png") ? "png" : contentType.contains("webp") ? "webp" : "jpg";
            }
        }

        String storedFilename = "receipt-" + UUID.randomUUID() + "." + extension;
        Path targetPath = this.uploadRoot.resolve(storedFilename).normalize();
        if (!targetPath.startsWith(this.uploadRoot)) {
            throw new BadRequestException("Invalid receipt file path");
        }

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            return storedFilename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store receipt photo", ex);
        }
    }

    public String storeSeededSvgReceipt(String filename, String svgContent) {
        Path targetPath = this.uploadRoot.resolve(filename).normalize();
        if (!targetPath.startsWith(this.uploadRoot)) {
            throw new BadRequestException("Invalid seeded receipt path");
        }
        try {
            Files.writeString(targetPath, svgContent, StandardCharsets.UTF_8);
            return filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to write seeded receipt sample", ex);
        }
    }

    public Resource loadReceiptAsResource(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new ResourceNotFoundException("No receipt file attached to this transaction");
        }
        Path filePath = this.uploadRoot.resolve(filename).normalize();
        if (!filePath.startsWith(this.uploadRoot) || !Files.exists(filePath)) {
            throw new ResourceNotFoundException("Receipt image not found: " + filename);
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Receipt image is unreadable: " + filename);
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid receipt file URL");
        }
    }

    public MediaType resolveMediaType(String filename) {
        String ext = extractExtension(filename);
        return switch (ext) {
            case "png" -> MediaType.IMAGE_PNG;
            case "webp" -> MediaType.parseMediaType("image/webp");
            case "svg" -> MediaType.parseMediaType("image/svg+xml");
            default -> MediaType.IMAGE_JPEG;
        };
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }
}
