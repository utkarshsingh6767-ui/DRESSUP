package com.dressup.dto;

import java.util.List;

public record AiRecommendationResponse(
        boolean aiConfigured,
        String mode,
        String providerMessage,
        List<AiOutfitSuggestionDto> suggestions
) {}
