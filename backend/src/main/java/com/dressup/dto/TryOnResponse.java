package com.dressup.dto;

import java.util.List;

public record TryOnResponse(
        boolean providerConfigured,
        String providerName,
        String status,
        String setupMessage,
        String personPhotoUrl,
        String generatedPreviewUrl,
        List<ClothingItemDto> selectedItems
) {}
