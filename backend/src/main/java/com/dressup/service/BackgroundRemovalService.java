package com.dressup.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class BackgroundRemovalService {

    private static final Logger log = LoggerFactory.getLogger(BackgroundRemovalService.class);

    public record RemovalResult(
            boolean removed,
            String status,
            String message,
            ImageStorageService.StoredFile processedFile
    ) {}

    private final String provider;
    private final String removeBgApiKey;
    private final HttpClient httpClient;
    private final ImageStorageService imageStorageService;

    public BackgroundRemovalService(
            @Value("${dressup.background-removal.provider:REMOVE_BG}") String provider,
            @Value("${dressup.background-removal.remove-bg-api-key:}") String removeBgApiKey,
            HttpClient httpClient,
            ImageStorageService imageStorageService) {
        this.provider = provider != null ? provider.trim().toUpperCase() : "NONE";
        this.removeBgApiKey = removeBgApiKey != null ? removeBgApiKey.trim() : "";
        this.httpClient = httpClient;
        this.imageStorageService = imageStorageService;
    }

    public RemovalResult removeBackground(byte[] originalBytes, String originalFilename) {
        if ("NONE".equals(provider)) {
            return new RemovalResult(
                    false,
                    "UNAVAILABLE",
                    "Automatic background removal is disabled (BACKGROUND_REMOVAL_PROVIDER=NONE). Showing original image.",
                    null
            );
        }

        if ("REMOVE_BG".equals(provider)) {
            if (removeBgApiKey.isEmpty()) {
                return new RemovalResult(
                        false,
                        "UNAVAILABLE",
                        "Background removal API key (REMOVE_BG_API_KEY) is not configured. Original image saved without fake cutout.",
                        null
                );
            }
            return callRemoveBg(originalBytes, originalFilename);
        }

        return new RemovalResult(
                false,
                "UNAVAILABLE",
                "Background removal provider '" + provider + "' is not configured. Showing original image.",
                null
        );
    }

    private RemovalResult callRemoveBg(byte[] originalBytes, String originalFilename) {
        try {
            String boundary = "----DressupBoundary" + UUID.randomUUID();
            byte[] multipartBody = buildMultipartBody(boundary, originalBytes, originalFilename);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.remove.bg/v1.0/removebg"))
                    .timeout(Duration.ofSeconds(30))
                    .header("X-Api-Key", removeBgApiKey)
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody))
                    .build();

            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 200 && response.body() != null && response.body().length > 0) {
                ImageStorageService.StoredFile stored = imageStorageService.storeBytes(
                        response.body(), "image/png", "processed", "png");
                return new RemovalResult(
                        true,
                        "COMPLETED",
                        "Background removed automatically and saved as transparent PNG.",
                        stored
                );
            }

            String errorBody = response.body() != null ? new String(response.body(), StandardCharsets.UTF_8) : "";
            log.warn("remove.bg returned status {}: {}", response.statusCode(), errorBody);
            return new RemovalResult(
                    false,
                    "FALLBACK_ORIGINAL",
                    "Background removal provider returned HTTP " + response.statusCode() + ". Original image saved.",
                    null
            );
        } catch (Exception ex) {
            log.warn("Background removal call failed: {}", ex.getMessage());
            return new RemovalResult(
                    false,
                    "FALLBACK_ORIGINAL",
                    "Background removal service was unreachable (" + ex.getMessage() + "). Original image saved.",
                    null
            );
        }
    }

    private byte[] buildMultipartBody(String boundary, byte[] imageBytes, String filename) throws IOException {
        String safeFilename = (filename == null || filename.isBlank()) ? "garment.jpg" : filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(("Content-Disposition: form-data; name=\"image_file\"; filename=\"" + safeFilename + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(("Content-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(imageBytes);
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));

        out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.write("Content-Disposition: form-data; name=\"size\"\r\n\r\nauto\r\n".getBytes(StandardCharsets.UTF_8));

        out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }
}
