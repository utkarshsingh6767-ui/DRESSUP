package com.dressup.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OutfitRequest(
        @NotBlank(message = "Outfit name is required")
        @Size(max = 160, message = "Outfit name cannot exceed 160 characters")
        String name,
        @Size(max = 100)
        String occasion,
        @Size(max = 64)
        String season,
        String notes,
        @Size(max = 64)
        String canvasBackground,
        boolean aiGenerated,
        @NotEmpty(message = "Add at least one clothing item to save an outfit")
        @Valid
        List<OutfitItemRequest> items
) {}
