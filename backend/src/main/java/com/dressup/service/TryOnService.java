package com.dressup.service;

import com.dressup.dto.ClothingItemDto;
import com.dressup.dto.TryOnResponse;
import com.dressup.entity.ClothingItem;
import com.dressup.entity.User;
import com.dressup.entity.UserPreferences;
import com.dressup.exception.BadRequestException;
import com.dressup.exception.ResourceNotFoundException;
import com.dressup.repository.ClothingItemRepository;
import com.dressup.repository.UserPreferencesRepository;
import com.dressup.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TryOnService {

    private static final Logger log = LoggerFactory.getLogger(TryOnService.class);

    private final String provider;
    private final String apiKey;
    private final String apiUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final ImageStorageService imageStorageService;
    private final ClothingItemRepository clothingItemRepository;
    private final UserRepository userRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final DtoMapper dtoMapper;

    public TryOnService(
            @Value("${dressup.try-on.provider:NONE}") String provider,
            @Value("${dressup.try-on.api-key:}") String apiKey,
            @Value("${dressup.try-on.api-url:}") String apiUrl,
            HttpClient httpClient,
            ObjectMapper objectMapper,
            ImageStorageService imageStorageService,
            ClothingItemRepository clothingItemRepository,
            UserRepository userRepository,
            UserPreferencesRepository preferencesRepository,
            DtoMapper dtoMapper) {
        this.provider = provider != null ? provider.trim().toUpperCase() : "NONE";
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.apiUrl = apiUrl != null ? apiUrl.trim() : "";
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.imageStorageService = imageStorageService;
        this.clothingItemRepository = clothingItemRepository;
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.dtoMapper = dtoMapper;
    }

    public boolean isConfigured() {
        return !"NONE".equals(provider) && !provider.isEmpty() && !apiKey.isEmpty();
    }

    @Transactional
    public TryOnResponse generateTryOn(Long userId, MultipartFile personPhoto, List<Long> clothingItemIds) {
        if (clothingItemIds == null || clothingItemIds.isEmpty()) {
            throw new BadRequestException("Select at least one clothing item from your wardrobe.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        List<ClothingItem> items = clothingItemRepository.findByUserIdAndIdIn(userId, clothingItemIds);
        if (items.isEmpty()) {
            throw new BadRequestException("Selected clothing items were not found in your wardrobe.");
        }
        List<ClothingItemDto> selectedDtos = items.stream().map(dtoMapper::toClothingItemDto).toList();

        UserPreferences prefs = preferencesRepository.findByUserId(userId).orElseGet(() -> {
            UserPreferences created = new UserPreferences();
            created.setUser(user);
            return preferencesRepository.save(created);
        });

        String personPhotoUrl = prefs.getTryOnDefaultPhotoUrl();
        if (personPhoto != null && !personPhoto.isEmpty()) {
            imageStorageService.validateImageFile(personPhoto);
            try {
                byte[] bytes = personPhoto.getBytes();
                ImageStorageService.StoredFile stored = imageStorageService.storeBytes(
                        bytes,
                        personPhoto.getContentType() != null ? personPhoto.getContentType() : "image/jpeg",
                        "try-on",
                        null
                );
                personPhotoUrl = stored.url();
                prefs.setTryOnDefaultPhotoUrl(personPhotoUrl);
                preferencesRepository.save(prefs);
            } catch (IOException ex) {
                throw new BadRequestException("Could not read uploaded portrait image.");
            }
        }

        if (personPhotoUrl == null || personPhotoUrl.isBlank()) {
            throw new BadRequestException("Please upload a full-body or upper-body photograph first.");
        }

        if (!isConfigured()) {
            return new TryOnResponse(
                    false,
                    provider,
                    "SETUP_REQUIRED",
                    "Virtual try-on provider credentials (TRYON_PROVIDER and TRYON_API_KEY) are not configured. Displaying an interactive sample overlay preview rather than an AI-rendered try-on image.",
                    personPhotoUrl,
                    null,
                    selectedDtos
            );
        }

        try {
            String endpoint = !apiUrl.isEmpty() ? apiUrl : "https://api.fashn.ai/v1/run";
            Map<String, Object> body = Map.of(
                    "model_image", personPhotoUrl,
                    "garment_image", selectedDtos.get(0).imageUrl(),
                    "category", mapCategoryToTryOn(selectedDtos.get(0).categoryName())
            );
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(45))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode json = objectMapper.readTree(response.body());
                String outputUrl = json.path("output").isArray() && !json.path("output").isEmpty()
                        ? json.path("output").get(0).asText(null)
                        : json.path("output_url").asText(null);
                if (outputUrl != null && !outputUrl.isBlank()) {
                    return new TryOnResponse(
                            true,
                            provider,
                            "COMPLETED",
                            "Virtual try-on generated via " + provider + ".",
                            personPhotoUrl,
                            outputUrl,
                            selectedDtos
                    );
                }
            }

            return new TryOnResponse(
                    true,
                    provider,
                    "PROVIDER_PENDING",
                    "Try-on provider responded with HTTP " + response.statusCode()
                            + ". Showing sample overlay preview while provider finishes or requires publicly reachable image URLs.",
                    personPhotoUrl,
                    null,
                    selectedDtos
            );
        } catch (Exception ex) {
            log.warn("Virtual try-on request failed: {}", ex.getMessage());
            return new TryOnResponse(
                    true,
                    provider,
                    "PROVIDER_ERROR",
                    "Try-on provider request failed (" + ex.getMessage() + "). Showing sample overlay preview instead.",
                    personPhotoUrl,
                    null,
                    selectedDtos
            );
        }
    }

    private String mapCategoryToTryOn(String categoryName) {
        if (categoryName == null) return "tops";
        String lower = categoryName.toLowerCase();
        if (lower.contains("dress")) return "one-pieces";
        if (lower.contains("trouser") || lower.contains("jean") || lower.contains("short") || lower.contains("skirt")) {
            return "bottoms";
        }
        return "tops";
    }
}
