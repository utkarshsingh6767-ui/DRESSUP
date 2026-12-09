package com.dressup.dto;

import java.util.List;

public record AiAnalyzeClothingResponse(
        boolean aiConfigured,
        String mode,
        String providerMessage,
        String suggestedName,
        Long suggestedCategoryId,
        String suggestedCategoryName,
        String primaryColour,
        List<String> detectedColours,
        List<String> suggestedSeasons,
        List<String> suggestedOccasions,
        List<String> suggestedTags
) {}
