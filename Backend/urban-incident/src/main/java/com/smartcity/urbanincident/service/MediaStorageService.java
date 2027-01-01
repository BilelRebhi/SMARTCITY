package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/** Stores uploaded incident/result photos on disk and serves them back via GET /api/media/{filename}. */
@Service
public class MediaStorageService {

    private final Path uploadDir;

    public MediaStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(uploadDir);
        } catch (IOException ignored) {
            // Created lazily on first store() otherwise.
        }
    }

    public String store(MultipartFile file) {
        try {
            Files.createDirectories(uploadDir);
            String original = file.getOriginalFilename() == null ? "photo" : file.getOriginalFilename();
            String safeName = UUID.randomUUID() + "-" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
            Path target = uploadDir.resolve(safeName);
            Files.copy(file.getInputStream(), target);
            return "/api/media/" + safeName;
        } catch (IOException ex) {
            throw new BusinessException("Could not store uploaded photo: " + ex.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public Path resolve(String filename) {
        // Prevent path traversal (../ etc.)
        String clean = Paths.get(filename).getFileName().toString();
        return uploadDir.resolve(clean);
    }

    /** Bytes of a previously uploaded photo (for server-side photo triage). Null when not a local upload. */
    public byte[] loadBytes(String url) {
        if (url == null || !url.startsWith("/api/media/")) return null;
        try {
            Path path = resolve(url.substring("/api/media/".length()));
            return Files.exists(path) ? Files.readAllBytes(path) : null;
        } catch (IOException ex) {
            return null;
        }
    }
}
