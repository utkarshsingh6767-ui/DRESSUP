package com.dressup.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserSummaryDto user
) {}
