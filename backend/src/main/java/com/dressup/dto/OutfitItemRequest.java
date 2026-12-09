package com.dressup.dto;

import jakarta.validation.constraints.NotNull;

public record OutfitItemRequest(
        @NotNull(message = "clothingItemId is required")
        Long clothingItemId,
        double positionX,
        double positionY,
        double width,
        double height,
        double rotation,
        int zIndex
) {}
