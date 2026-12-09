package com.dressup.dto;

public record OutfitItemDto(
        Long id,
        Long clothingItemId,
        String clothingName,
        String categoryName,
        String primaryColour,
        String imageUrl,
        boolean backgroundRemoved,
        double positionX,
        double positionY,
        double width,
        double height,
        double rotation,
        int zIndex
) {}
