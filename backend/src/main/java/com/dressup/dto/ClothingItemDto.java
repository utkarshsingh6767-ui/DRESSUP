package com.dressup.dto;

import java.time.Instant;
import java.util.List;

public record ClothingItemDto(
        Long id,
        String name,
        Long categoryId,
        String categoryName,
        String categorySlug,
        String brand,
        String primaryColour,
        List<String> colours,
        List<String> seasons,
        List<String> occasions,
        List<String> tags,
        String imageUrl,
        String originalImageUrl,
        boolean backgroundRemoved,
        String backgroundRemovalStatus,
        String backgroundRemovalMessage,
        boolean aiDetected,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {}
