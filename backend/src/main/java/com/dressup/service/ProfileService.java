package com.dressup.service;

import com.dressup.dto.ProfileDto;
import com.dressup.dto.ProfileUpdateRequest;
import com.dressup.entity.User;
import com.dressup.entity.UserPreferences;
import com.dressup.exception.BadRequestException;
import com.dressup.exception.ResourceNotFoundException;
import com.dressup.repository.ClothingItemRepository;
import com.dressup.repository.OutfitRepository;
import com.dressup.repository.UserPreferencesRepository;
import com.dressup.repository.UserRepository;
import java.io.IOException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final ClothingItemRepository clothingItemRepository;
    private final OutfitRepository outfitRepository;
    private final ImageStorageService imageStorageService;
    private final JsonListCodec jsonListCodec;

    public ProfileService(
            UserRepository userRepository,
            UserPreferencesRepository preferencesRepository,
            ClothingItemRepository clothingItemRepository,
            OutfitRepository outfitRepository,
            ImageStorageService imageStorageService,
            JsonListCodec jsonListCodec) {
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.clothingItemRepository = clothingItemRepository;
        this.outfitRepository = outfitRepository;
        this.imageStorageService = imageStorageService;
        this.jsonListCodec = jsonListCodec;
    }

    @Transactional(readOnly = true)
    public ProfileDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        UserPreferences prefs = preferencesRepository.findByUserId(userId).orElse(null);
        return buildProfileDto(user, prefs);
    }

    @Transactional
    public ProfileDto updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        user.setName(req.name().trim());
        userRepository.save(user);

        UserPreferences prefs = preferencesRepository.findByUserId(userId).orElseGet(() -> {
            UserPreferences created = new UserPreferences();
            created.setUser(user);
            return created;
        });

        if (req.preferredStyles() != null) {
            prefs.setPreferredStyles(jsonListCodec.toJson(req.preferredStyles()));
        }
        if (req.favouriteColours() != null) {
            prefs.setFavouriteColours(jsonListCodec.toJson(req.favouriteColours()));
        }
        if (req.defaultWeatherUnit() != null && !req.defaultWeatherUnit().isBlank()) {
            prefs.setDefaultWeatherUnit(req.defaultWeatherUnit().trim().toUpperCase());
        }
        if (req.emailReminders() != null) {
            prefs.setEmailReminders(req.emailReminders());
        }

        UserPreferences savedPrefs = preferencesRepository.save(prefs);
        return buildProfileDto(user, savedPrefs);
    }

    @Transactional
    public ProfileDto uploadProfilePhoto(Long userId, MultipartFile file) {
        imageStorageService.validateImageFile(file);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        try {
            byte[] bytes = file.getBytes();
            String mime = file.getContentType() != null ? file.getContentType() : "image/jpeg";
            ImageStorageService.StoredFile stored = imageStorageService.storeBytes(bytes, mime, "profiles", null);
            user.setProfilePhotoUrl(stored.url());
            userRepository.save(user);
        } catch (IOException ex) {
            throw new BadRequestException("Could not read uploaded profile photo.");
        }

        UserPreferences prefs = preferencesRepository.findByUserId(userId).orElse(null);
        return buildProfileDto(user, prefs);
    }

    private ProfileDto buildProfileDto(User user, UserPreferences prefs) {
        long itemsCount = clothingItemRepository.countByUserId(user.getId());
        long outfitsCount = outfitRepository.countByUserId(user.getId());

        return new ProfileDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAuthProvider().name(),
                user.getProfilePhotoUrl(),
                prefs != null ? jsonListCodec.fromJson(prefs.getPreferredStyles()) : List.of(),
                prefs != null ? jsonListCodec.fromJson(prefs.getFavouriteColours()) : List.of(),
                prefs != null ? prefs.getDefaultWeatherUnit() : "CELSIUS",
                prefs != null ? prefs.getTryOnDefaultPhotoUrl() : null,
                prefs == null || prefs.isEmailReminders(),
                itemsCount,
                outfitsCount,
                user.getCreatedAt()
        );
    }
}
