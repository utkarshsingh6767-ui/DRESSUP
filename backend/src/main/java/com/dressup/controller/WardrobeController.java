package com.dressup.controller;

import com.dressup.dto.ClothingCategoryDto;
import com.dressup.dto.ClothingItemDto;
import com.dressup.dto.ClothingItemUpdateRequest;
import com.dressup.security.UserPrincipal;
import com.dressup.service.WardrobeService;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/wardrobe")
public class WardrobeController {

    private final WardrobeService wardrobeService;

    public WardrobeController(WardrobeService wardrobeService) {
        this.wardrobeService = wardrobeService;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<ClothingCategoryDto>> categories() {
        return ResponseEntity.ok(wardrobeService.getCategories());
    }

    @GetMapping
    public ResponseEntity<List<ClothingItemDto>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String colour,
            @RequestParam(required = false) String season,
            @RequestParam(required = false) String occasion) {
        return ResponseEntity.ok(
                wardrobeService.listWardrobe(principal.getId(), search, categoryId, colour, season, occasion));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ClothingItemDto> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String primaryColour,
            @RequestParam(required = false) String colours,
            @RequestParam(required = false) String seasons,
            @RequestParam(required = false) String occasions,
            @RequestParam(required = false) String tags,
            @RequestParam(required = false) String notes,
            @RequestParam(defaultValue = "true") boolean autoAnalyze) {
        ClothingItemDto created = wardrobeService.createItem(
                principal.getId(),
                file,
                name,
                categoryId,
                brand,
                primaryColour,
                parseCsv(colours),
                parseCsv(seasons),
                parseCsv(occasions),
                parseCsv(tags),
                notes,
                autoAnalyze
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClothingItemDto> get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(wardrobeService.getItem(principal.getId(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClothingItemDto> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ClothingItemUpdateRequest request) {
        return ResponseEntity.ok(wardrobeService.updateItem(principal.getId(), id, request));
    }

    @PutMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ClothingItemDto> replaceImage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(wardrobeService.replaceItemImage(principal.getId(), id, file));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        wardrobeService.deleteItem(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }

    private List<String> parseCsv(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
