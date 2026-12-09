package com.dressup.controller;

import com.dressup.dto.OutfitDto;
import com.dressup.dto.OutfitRequest;
import com.dressup.security.UserPrincipal;
import com.dressup.service.OutfitService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/outfits")
public class OutfitController {

    private final OutfitService outfitService;

    public OutfitController(OutfitService outfitService) {
        this.outfitService = outfitService;
    }

    @GetMapping
    public ResponseEntity<List<OutfitDto>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(outfitService.listOutfits(principal.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OutfitDto> get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(outfitService.getOutfit(principal.getId(), id));
    }

    @PostMapping
    public ResponseEntity<OutfitDto> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody OutfitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(outfitService.createOutfit(principal.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OutfitDto> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody OutfitRequest request) {
        return ResponseEntity.ok(outfitService.updateOutfit(principal.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        outfitService.deleteOutfit(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
