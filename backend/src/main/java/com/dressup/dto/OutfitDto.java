package com.dressup.dto;

import java.time.Instant;
import java.util.List;

public record OutfitDto(
        Long id,
        String name,
        String occasion,
        String season,
        String notes,
        String canvasBackground,
        String previewImageUrl,
        boolean aiGenerated,
        List<OutfitItemDto> items,
        Instant createdAt,
        Instant updatedAt
) {}
