package com.dressup.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.dressup.exception.BadRequestException;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageStorageService {

    private static final Logger log = LoggerFactory.getLogger(ImageStorageService.class);
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of("image/png", "image/jpeg", "image/jpg", "image/webp");

    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final Path localUploadDir;
    private final long maxUploadSizeBytes;

    private Cloudinary cloudinary;

    public record StoredFile(
            String url,
            String provider,
            String publicId,
            String mimeType,
            long sizeBytes
    ) {}

    public ImageStorageService(
            @Value("${dressup.cloudinary.cloud-name:}") String cloudName,
            @Value("${dressup.cloudinary.api-key:}") String apiKey,
            @Value("${dressup.cloudinary.api-secret:}") String apiSecret,
            @Value("${dressup.storage.local-upload-dir:./uploads}") String localUploadDir,
            @Value("${dressup.storage.max-upload-size-bytes:10485760}") long maxUploadSizeBytes) {
        this.cloudName = cloudName != null ? cloudName.trim() : "";
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.apiSecret = apiSecret != null ? apiSecret.trim() : "";
        this.localUploadDir = Paths.get(localUploadDir).toAbsolutePath().normalize();
        this.maxUploadSizeBytes = maxUploadSizeBytes;
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(localUploadDir);
        if (isCloudinaryConfigured()) {
            this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                    "cloud_name", cloudName,
                    "api_key", apiKey,
                    "api_secret", apiSecret,
                    "secure", true
            ));
            log.info("Cloudinary storage initialized for cloud '{}'.", cloudName);
        } else {
            log.info("Cloudinary credentials not set. Using secure local storage at {}.", localUploadDir);
        }
    }

    public boolean isCloudinaryConfigured() {
        return !cloudName.isEmpty() && !apiKey.isEmpty() && !apiSecret.isEmpty();
    }

    public void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }
        if (file.getSize() > maxUploadSizeBytes) {
            throw new BadRequestException("Image file exceeds the maximum allowed size of 10 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only PNG, JPG/JPEG, and WEBP image files are allowed.");
        }
        try {
            byte[] header = file.getBytes();
            if (!hasValidImageSignature(header)) {
                throw new BadRequestException("The uploaded file does not appear to be a valid PNG, JPEG, or WEBP image.");
            }
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded image bytes.");
        }
    }

    public StoredFile storeBytes(byte[] bytes, String mimeType, String folder, String preferredExtension) {
        if (isCloudinaryConfigured()) {
            try {
                Map<?, ?> uploadResult = cloudinary.uploader().upload(bytes, ObjectUtils.asMap(
                        "folder", "dressup/" + folder,
                        "resource_type", "image"
                ));
                String secureUrl = String.valueOf(uploadResult.get("secure_url"));
                String publicId = String.valueOf(uploadResult.get("public_id"));
                return new StoredFile(secureUrl, "CLOUDINARY", publicId, mimeType, bytes.length);
            } catch (Exception ex) {
                log.warn("Cloudinary upload failed ({}), falling back to local storage.", ex.getMessage());
            }
        }

        String ext = normalizeExtension(preferredExtension, mimeType);
        String filename = UUID.randomUUID() + "." + ext;
        Path target = localUploadDir.resolve(filename).normalize();
        if (!target.startsWith(localUploadDir)) {
            throw new BadRequestException("Invalid target upload path.");
        }
        try {
            Files.write(target, bytes);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist uploaded image.", ex);
        }
        return new StoredFile("/api/uploads/" + filename, "LOCAL", filename, mimeType, bytes.length);
    }

    public Path resolveLocalFile(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new BadRequestException("Invalid file name.");
        }
        Path resolved = localUploadDir.resolve(filename).normalize();
        if (!resolved.startsWith(localUploadDir)) {
            throw new BadRequestException("Invalid file path.");
        }
        return resolved;
    }

    private String normalizeExtension(String preferredExtension, String mimeType) {
        if (preferredExtension != null && !preferredExtension.isBlank()) {
            return preferredExtension.replace(".", "").toLowerCase();
        }
        if ("image/png".equalsIgnoreCase(mimeType)) {
            return "png";
        }
        if ("image/webp".equalsIgnoreCase(mimeType)) {
            return "webp";
        }
        return "jpg";
    }

    private boolean hasValidImageSignature(byte[] b) {
        if (b == null || b.length < 12) {
            return false;
        }
        // PNG: 89 50 4E 47
        boolean isPng = (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47;
        // JPEG: FF D8 FF
        boolean isJpg = (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
        // WEBP: RIFF....WEBP
        boolean isWebp = b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
        return isPng || isJpg || isWebp;
    }
}
