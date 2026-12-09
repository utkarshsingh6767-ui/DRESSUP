package com.dressup.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

public record ClothingItemUpdateRequest(
        @Size(min = 1, max = 160, message = "Item name must be between 1 and 160 characters")
        String name,
        Long categoryId,
        @Size(max = 120)
        String brand,
        @Size(max = 64)
        String primaryColour,
        List<String> colours,
        List<String> seasons,
        List<String> occasions,
        List<String> tags,
        String notes
) {}
