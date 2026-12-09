package com.dressup.repository;

import com.dressup.entity.ClothingItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClothingItemRepository extends JpaRepository<ClothingItem, Long> {

    @EntityGraph(attributePaths = {"category", "uploadedImage"})
    List<ClothingItem> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"category", "uploadedImage"})
    List<ClothingItem> findTop6ByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"category", "uploadedImage"})
    Optional<ClothingItem> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    @EntityGraph(attributePaths = {"category", "uploadedImage"})
    List<ClothingItem> findByUserIdAndIdIn(Long userId, List<Long> ids);
}
