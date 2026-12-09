package com.dressup.dto;

import java.util.List;

public record DashboardSummaryDto(
        String userName,
        long totalWardrobeItems,
        long totalSavedOutfits,
        long plannedThisWeek,
        List<ClothingItemDto> recentlyAddedClothes,
        List<OutfitDto> recentlyCreatedOutfits,
        CalendarEntryDto todaysOutfit,
        AiRecommendationResponse stylistPreview
) {}
