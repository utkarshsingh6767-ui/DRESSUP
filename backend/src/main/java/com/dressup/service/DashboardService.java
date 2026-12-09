package com.dressup.service;

import com.dressup.dto.*;
import com.dressup.entity.OutfitCalendarEntry;
import com.dressup.entity.User;
import com.dressup.exception.ResourceNotFoundException;
import com.dressup.repository.ClothingItemRepository;
import com.dressup.repository.OutfitCalendarRepository;
import com.dressup.repository.OutfitRepository;
import com.dressup.repository.UserRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final ClothingItemRepository clothingItemRepository;
    private final OutfitRepository outfitRepository;
    private final OutfitCalendarRepository calendarRepository;
    private final GeminiAiService geminiAiService;
    private final DtoMapper dtoMapper;

    public DashboardService(
            UserRepository userRepository,
            ClothingItemRepository clothingItemRepository,
            OutfitRepository outfitRepository,
            OutfitCalendarRepository calendarRepository,
            GeminiAiService geminiAiService,
            DtoMapper dtoMapper) {
        this.userRepository = userRepository;
        this.clothingItemRepository = clothingItemRepository;
        this.outfitRepository = outfitRepository;
        this.calendarRepository = calendarRepository;
        this.geminiAiService = geminiAiService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getSummary(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        long totalItems = clothingItemRepository.countByUserId(userId);
        long totalOutfits = outfitRepository.countByUserId(userId);

        LocalDate today = LocalDate.now();
        List<OutfitCalendarEntry> weekEntries = calendarRepository
                .findByUserIdAndPlannedDateBetweenOrderByPlannedDateAsc(userId, today, today.plusDays(6));

        CalendarEntryDto todaysOutfit = calendarRepository
                .findByUserIdAndPlannedDateOrderByCreatedAtDesc(userId, today)
                .stream()
                .findFirst()
                .map(dtoMapper::toCalendarEntryDto)
                .orElse(null);

        List<ClothingItemDto> recentItems = clothingItemRepository
                .findTop6ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(dtoMapper::toClothingItemDto)
                .toList();

        List<OutfitDto> recentOutfits = outfitRepository
                .findTop4ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(dtoMapper::toOutfitDto)
                .toList();

        AiRecommendationResponse stylistPreview = geminiAiService.recommendOutfits(
                userId,
                new AiRecommendationRequest("Daily Editorial", "Mild", "Modern Chic", "Soft Pastels", "Flexible", "Smart Casual")
        );

        return new DashboardSummaryDto(
                user.getName(),
                totalItems,
                totalOutfits,
                weekEntries.size(),
                recentItems,
                recentOutfits,
                todaysOutfit,
                stylistPreview
        );
    }
}
