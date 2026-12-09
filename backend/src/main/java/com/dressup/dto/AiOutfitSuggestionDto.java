package com.dressup.dto;

import java.util.List;

public record AiOutfitSuggestionDto(
        String title,
        String occasion,
        String styleSummary,
        String reasoning,
        List<Long> clothingItemIds,
        List<ClothingItemDto> matchedItems,
        List<String> suggestedAccessories,
        String alternativeTip
) {}
