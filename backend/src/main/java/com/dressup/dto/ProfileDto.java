package com.dressup.dto;

import java.time.Instant;
import java.util.List;

public record ProfileDto(
        Long id,
        String name,
        String email,
        String authProvider,
        String profilePhotoUrl,
        List<String> preferredStyles,
        List<String> favouriteColours,
        String defaultWeatherUnit,
        String tryOnDefaultPhotoUrl,
        boolean emailReminders,
        long totalClothingItems,
        long totalOutfits,
        Instant createdAt
) {}
