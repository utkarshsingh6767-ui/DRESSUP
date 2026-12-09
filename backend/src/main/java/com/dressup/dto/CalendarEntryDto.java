package com.dressup.dto;

import java.time.Instant;
import java.time.LocalDate;

public record CalendarEntryDto(
        Long id,
        LocalDate plannedDate,
        String eventTitle,
        String occasion,
        String notes,
        OutfitDto outfit,
        Instant createdAt,
        Instant updatedAt
) {}
