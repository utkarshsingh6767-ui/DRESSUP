package com.dressup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ProfileUpdateRequest(
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
        String name,
        List<String> preferredStyles,
        List<String> favouriteColours,
        @Size(max = 16)
        String defaultWeatherUnit,
        Boolean emailReminders
) {}
