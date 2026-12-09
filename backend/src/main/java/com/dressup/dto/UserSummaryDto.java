package com.dressup.dto;

import java.util.List;

public record UserSummaryDto(
        Long id,
        String name,
        String email,
        String authProvider,
        String profilePhotoUrl,
        List<String> preferredStyles,
        List<String> favouriteColours
) {}
