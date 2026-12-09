package com.dressup.controller;

import com.dressup.dto.TryOnResponse;
import com.dressup.exception.BadRequestException;
import com.dressup.security.UserPrincipal;
import com.dressup.service.TryOnService;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/try-on")
public class TryOnController {

    private final TryOnService tryOnService;

    public TryOnController(TryOnService tryOnService) {
        this.tryOnService = tryOnService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TryOnResponse> tryOn(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestPart(value = "personPhoto", required = false) MultipartFile personPhoto,
            @RequestParam("clothingItemIds") String clothingItemIdsCsv) {
        List<Long> ids;
        try {
            ids = Arrays.stream(clothingItemIdsCsv.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Long::parseLong)
                    .toList();
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid clothingItemIds parameter.");
        }
        return ResponseEntity.ok(tryOnService.generateTryOn(principal.getId(), personPhoto, ids));
    }
}
