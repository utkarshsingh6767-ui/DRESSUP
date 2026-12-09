package com.dressup.controller;

import com.dressup.dto.CalendarEntryDto;
import com.dressup.dto.CalendarEntryRequest;
import com.dressup.security.UserPrincipal;
import com.dressup.service.CalendarService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/calendar")
public class CalendarController {

    private final CalendarService calendarService;

    public CalendarController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @GetMapping
    public ResponseEntity<List<CalendarEntryDto>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return ResponseEntity.ok(calendarService.getCalendarEntries(principal.getId(), year, month));
    }

    @PostMapping
    public ResponseEntity<CalendarEntryDto> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CalendarEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(calendarService.createEntry(principal.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CalendarEntryDto> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CalendarEntryRequest request) {
        return ResponseEntity.ok(calendarService.updateEntry(principal.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        calendarService.deleteEntry(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
