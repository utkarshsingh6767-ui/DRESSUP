package com.dressup.dto;

import jakarta.validation.constraints.Size;

public record AiRecommendationRequest(
        @Size(max = 100)
        String occasion,
        @Size(max = 100)
        String weather,
        @Size(max = 100)
        String preferredStyle,
        @Size(max = 100)
        String colourPreference,
        @Size(max = 64)
        String budget,
        @Size(max = 64)
        String formalityLevel
) {}
