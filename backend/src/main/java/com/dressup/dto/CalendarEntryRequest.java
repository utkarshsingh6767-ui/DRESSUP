package com.dressup.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CalendarEntryRequest(
        @NotNull(message = "outfitId is required")
        Long outfitId,
        @NotNull(message = "plannedDate is required")
        LocalDate plannedDate,
        @Size(max = 160)
        String eventTitle,
        @Size(max = 100)
        String occasion,
        String notes
) {}
