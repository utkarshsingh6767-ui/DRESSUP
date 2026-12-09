package com.dressup.service;

import com.dressup.dto.CalendarEntryDto;
import com.dressup.dto.CalendarEntryRequest;
import com.dressup.entity.Outfit;
import com.dressup.entity.OutfitCalendarEntry;
import com.dressup.entity.User;
import com.dressup.exception.ResourceNotFoundException;
import com.dressup.repository.OutfitCalendarRepository;
import com.dressup.repository.OutfitRepository;
import com.dressup.repository.UserRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CalendarService {

    private final OutfitCalendarRepository calendarRepository;
    private final OutfitRepository outfitRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    public CalendarService(
            OutfitCalendarRepository calendarRepository,
            OutfitRepository outfitRepository,
            UserRepository userRepository,
            DtoMapper dtoMapper) {
        this.calendarRepository = calendarRepository;
        this.outfitRepository = outfitRepository;
        this.userRepository = userRepository;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<CalendarEntryDto> getCalendarEntries(Long userId, Integer year, Integer month) {
        List<OutfitCalendarEntry> entries;
        if (year != null && month != null && month >= 1 && month <= 12) {
            YearMonth ym = YearMonth.of(year, month);
            LocalDate start = ym.atDay(1);
            LocalDate end = ym.atEndOfMonth();
            entries = calendarRepository.findByUserIdAndPlannedDateBetweenOrderByPlannedDateAsc(userId, start, end);
        } else {
            entries = calendarRepository.findByUserIdOrderByPlannedDateAsc(userId);
        }
        return entries.stream().map(dtoMapper::toCalendarEntryDto).toList();
    }

    @Transactional
    public CalendarEntryDto createEntry(Long userId, CalendarEntryRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        Outfit outfit = outfitRepository.findByIdAndUserId(req.outfitId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected outfit was not found in your account."));

        OutfitCalendarEntry entry = new OutfitCalendarEntry();
        entry.setUser(user);
        entry.setOutfit(outfit);
        entry.setPlannedDate(req.plannedDate());
        entry.setEventTitle(trimToNull(req.eventTitle()));
        entry.setOccasion(trimToNull(req.occasion()));
        entry.setNotes(trimToNull(req.notes()));

        return dtoMapper.toCalendarEntryDto(calendarRepository.save(entry));
    }

    @Transactional
    public CalendarEntryDto updateEntry(Long userId, Long entryId, CalendarEntryRequest req) {
        OutfitCalendarEntry entry = calendarRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar entry not found."));
        Outfit outfit = outfitRepository.findByIdAndUserId(req.outfitId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected outfit was not found in your account."));

        entry.setOutfit(outfit);
        entry.setPlannedDate(req.plannedDate());
        entry.setEventTitle(trimToNull(req.eventTitle()));
        entry.setOccasion(trimToNull(req.occasion()));
        entry.setNotes(trimToNull(req.notes()));

        return dtoMapper.toCalendarEntryDto(calendarRepository.save(entry));
    }

    @Transactional
    public void deleteEntry(Long userId, Long entryId) {
        OutfitCalendarEntry entry = calendarRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar entry not found."));
        calendarRepository.delete(entry);
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
