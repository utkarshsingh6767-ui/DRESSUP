package com.dressup.controller;

import com.dressup.dto.AiAnalyzeClothingResponse;
import com.dressup.dto.AiRecommendationRequest;
import com.dressup.dto.AiRecommendationResponse;
import com.dressup.exception.BadRequestException;
import com.dressup.security.UserPrincipal;
import com.dressup.service.GeminiAiService;
import com.dressup.service.ImageStorageService;
import jakarta.validation.Valid;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GeminiAiService geminiAiService;
    private final ImageStorageService imageStorageService;

    public AiController(GeminiAiService geminiAiService, ImageStorageService imageStorageService) {
        this.geminiAiService = geminiAiService;
        this.imageStorageService = imageStorageService;
    }

    @PostMapping("/recommendations")
    public ResponseEntity<AiRecommendationResponse> recommendations(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody(required = false) AiRecommendationRequest request) {
        AiRecommendationRequest req = request != null
                ? request
                : new AiRecommendationRequest(null, null, null, null, null, null);
        return ResponseEntity.ok(geminiAiService.recommendOutfits(principal.getId(), req));
    }

    @PostMapping(value = "/analyze-clothing", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AiAnalyzeClothingResponse> analyzeClothing(
            @RequestPart("file") MultipartFile file) {
        imageStorageService.validateImageFile(file);
        try {
            return ResponseEntity.ok(geminiAiService.analyzeClothingImage(file.getBytes(), file.getContentType()));
        } catch (IOException ex) {
            throw new BadRequestException("Could not read uploaded image for analysis.");
        }
    }
}
