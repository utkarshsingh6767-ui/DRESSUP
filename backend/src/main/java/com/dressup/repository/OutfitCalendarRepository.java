package com.dressup.repository;

import com.dressup.entity.OutfitCalendarEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutfitCalendarRepository extends JpaRepository<OutfitCalendarEntry, Long> {

    @EntityGraph(attributePaths = {"outfit", "outfit.items", "outfit.items.clothingItem", "outfit.items.clothingItem.category"})
    List<OutfitCalendarEntry> findByUserIdAndPlannedDateBetweenOrderByPlannedDateAsc(
            Long userId, LocalDate startDate, LocalDate endDate);

    @EntityGraph(attributePaths = {"outfit", "outfit.items", "outfit.items.clothingItem", "outfit.items.clothingItem.category"})
    List<OutfitCalendarEntry> findByUserIdOrderByPlannedDateAsc(Long userId);

    @EntityGraph(attributePaths = {"outfit", "outfit.items", "outfit.items.clothingItem", "outfit.items.clothingItem.category"})
    List<OutfitCalendarEntry> findByUserIdAndPlannedDateOrderByCreatedAtDesc(Long userId, LocalDate plannedDate);

    @EntityGraph(attributePaths = {"outfit", "outfit.items", "outfit.items.clothingItem", "outfit.items.clothingItem.category"})
    Optional<OutfitCalendarEntry> findByIdAndUserId(Long id, Long userId);
}
