package com.dressup.service;

import com.dressup.dto.OutfitDto;
import com.dressup.dto.OutfitItemRequest;
import com.dressup.dto.OutfitRequest;
import com.dressup.entity.ClothingItem;
import com.dressup.entity.Outfit;
import com.dressup.entity.OutfitItem;
import com.dressup.entity.User;
import com.dressup.exception.BadRequestException;
import com.dressup.exception.ResourceNotFoundException;
import com.dressup.repository.ClothingItemRepository;
import com.dressup.repository.OutfitRepository;
import com.dressup.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutfitService {

    private final OutfitRepository outfitRepository;
    private final ClothingItemRepository clothingItemRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    public OutfitService(
            OutfitRepository outfitRepository,
            ClothingItemRepository clothingItemRepository,
            UserRepository userRepository,
            DtoMapper dtoMapper) {
        this.outfitRepository = outfitRepository;
        this.clothingItemRepository = clothingItemRepository;
        this.userRepository = userRepository;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<OutfitDto> listOutfits(Long userId) {
        return outfitRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(dtoMapper::toOutfitDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public OutfitDto getOutfit(Long userId, Long outfitId) {
        Outfit outfit = outfitRepository.findByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Outfit not found."));
        return dtoMapper.toOutfitDto(outfit);
    }

    @Transactional
    public OutfitDto createOutfit(Long userId, OutfitRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        Outfit outfit = new Outfit();
        outfit.setUser(user);
        applyOutfitFields(outfit, userId, req);

        Outfit saved = outfitRepository.save(outfit);
        return dtoMapper.toOutfitDto(saved);
    }

    @Transactional
    public OutfitDto updateOutfit(Long userId, Long outfitId, OutfitRequest req) {
        Outfit outfit = outfitRepository.findByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Outfit not found."));

        outfit.getItems().clear();
        applyOutfitFields(outfit, userId, req);

        Outfit saved = outfitRepository.save(outfit);
        return dtoMapper.toOutfitDto(saved);
    }

    @Transactional
    public void deleteOutfit(Long userId, Long outfitId) {
        Outfit outfit = outfitRepository.findByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Outfit not found."));
        outfitRepository.delete(outfit);
    }

    private void applyOutfitFields(Outfit outfit, Long userId, OutfitRequest req) {
        outfit.setName(req.name().trim());
        outfit.setOccasion(trimToNull(req.occasion()));
        outfit.setSeason(trimToNull(req.season()));
        outfit.setNotes(trimToNull(req.notes()));
        outfit.setCanvasBackground(req.canvasBackground() != null && !req.canvasBackground().isBlank()
                ? req.canvasBackground().trim()
                : "#FFFDF9");
        outfit.setAiGenerated(req.aiGenerated());

        List<Long> requestedIds = req.items().stream()
                .map(OutfitItemRequest::clothingItemId)
                .distinct()
                .toList();

        Map<Long, ClothingItem> ownedItems = clothingItemRepository.findByUserIdAndIdIn(userId, requestedIds)
                .stream()
                .collect(Collectors.toMap(ClothingItem::getId, item -> item));

        if (ownedItems.size() != requestedIds.size()) {
            throw new BadRequestException("One or more clothing items do not exist in your wardrobe.");
        }

        int fallbackZ = 1;
        for (OutfitItemRequest itemReq : req.items()) {
            ClothingItem clothingItem = ownedItems.get(itemReq.clothingItemId());
            OutfitItem oi = new OutfitItem();
            oi.setOutfit(outfit);
            oi.setClothingItem(clothingItem);
            oi.setPositionX(itemReq.positionX());
            oi.setPositionY(itemReq.positionY());
            oi.setWidth(itemReq.width() > 20 ? itemReq.width() : 160);
            oi.setHeight(itemReq.height() > 20 ? itemReq.height() : 160);
            oi.setRotation(itemReq.rotation());
            oi.setZIndex(itemReq.zIndex() > 0 ? itemReq.zIndex() : fallbackZ);
            outfit.getItems().add(oi);
            fallbackZ++;
        }

        if (!outfit.getItems().isEmpty()) {
            outfit.setPreviewImageUrl(outfit.getItems().get(0).getClothingItem().getImageUrl());
        }
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
