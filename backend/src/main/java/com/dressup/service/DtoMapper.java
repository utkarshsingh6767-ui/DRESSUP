package com.dressup.service;

import com.dressup.dto.*;
import com.dressup.entity.*;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DtoMapper {

    private final JsonListCodec jsonListCodec;

    public DtoMapper(JsonListCodec jsonListCodec) {
        this.jsonListCodec = jsonListCodec;
    }

    public UserSummaryDto toUserSummary(User user) {
        UserPreferences prefs = user.getPreferences();
        return new UserSummaryDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAuthProvider().name(),
                user.getProfilePhotoUrl(),
                prefs != null ? jsonListCodec.fromJson(prefs.getPreferredStyles()) : List.of(),
                prefs != null ? jsonListCodec.fromJson(prefs.getFavouriteColours()) : List.of()
        );
    }

    public ClothingCategoryDto toCategoryDto(ClothingCategory cat) {
        return new ClothingCategoryDto(
                cat.getId(),
                cat.getName(),
                cat.getSlug(),
                cat.getIconName(),
                cat.getDisplayOrder()
        );
    }

    public ClothingItemDto toClothingItemDto(ClothingItem item) {
        UploadedImage img = item.getUploadedImage();
        String bgStatus = img != null ? img.getBackgroundRemovalStatus() : (item.isBackgroundRemoved() ? "COMPLETED" : "UNAVAILABLE");
        String bgMsg = img != null ? img.getBackgroundRemovalMessage() : null;

        return new ClothingItemDto(
                item.getId(),
                item.getName(),
                item.getCategory().getId(),
                item.getCategory().getName(),
                item.getCategory().getSlug(),
                item.getBrand(),
                item.getPrimaryColour(),
                jsonListCodec.fromJson(item.getColoursJson()),
                jsonListCodec.fromJson(item.getSeasonsJson()),
                jsonListCodec.fromJson(item.getOccasionsJson()),
                jsonListCodec.fromJson(item.getTagsJson()),
                item.getImageUrl(),
                item.getOriginalImageUrl(),
                item.isBackgroundRemoved(),
                bgStatus,
                bgMsg,
                item.isAiDetected(),
                item.getNotes(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    public OutfitItemDto toOutfitItemDto(OutfitItem oi) {
        ClothingItem ci = oi.getClothingItem();
        return new OutfitItemDto(
                oi.getId(),
                ci.getId(),
                ci.getName(),
                ci.getCategory().getName(),
                ci.getPrimaryColour(),
                ci.getImageUrl(),
                ci.isBackgroundRemoved(),
                oi.getPositionX(),
                oi.getPositionY(),
                oi.getWidth(),
                oi.getHeight(),
                oi.getRotation(),
                oi.getZIndex()
        );
    }

    public OutfitDto toOutfitDto(Outfit outfit) {
        List<OutfitItemDto> items = outfit.getItems().stream()
                .sorted(Comparator.comparingInt(OutfitItem::getZIndex))
                .map(this::toOutfitItemDto)
                .toList();

        return new OutfitDto(
                outfit.getId(),
                outfit.getName(),
                outfit.getOccasion(),
                outfit.getSeason(),
                outfit.getNotes(),
                outfit.getCanvasBackground(),
                outfit.getPreviewImageUrl(),
                outfit.isAiGenerated(),
                items,
                outfit.getCreatedAt(),
                outfit.getUpdatedAt()
        );
    }

    public CalendarEntryDto toCalendarEntryDto(OutfitCalendarEntry entry) {
        return new CalendarEntryDto(
                entry.getId(),
                entry.getPlannedDate(),
                entry.getEventTitle(),
                entry.getOccasion(),
                entry.getNotes(),
                toOutfitDto(entry.getOutfit()),
                entry.getCreatedAt(),
                entry.getUpdatedAt()
        );
    }
}
