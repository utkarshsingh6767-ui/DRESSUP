package com.dressup.repository;

import com.dressup.entity.Outfit;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutfitRepository extends JpaRepository<Outfit, Long> {

    @EntityGraph(attributePaths = {"items", "items.clothingItem", "items.clothingItem.category"})
    List<Outfit> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"items", "items.clothingItem", "items.clothingItem.category"})
    List<Outfit> findTop4ByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"items", "items.clothingItem", "items.clothingItem.category"})
    Optional<Outfit> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
