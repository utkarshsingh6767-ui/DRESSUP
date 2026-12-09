package com.dressup.repository;

import com.dressup.entity.ClothingCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClothingCategoryRepository extends JpaRepository<ClothingCategory, Long> {
    List<ClothingCategory> findAllByOrderByDisplayOrderAsc();
    Optional<ClothingCategory> findByNameIgnoreCase(String name);
    Optional<ClothingCategory> findBySlugIgnoreCase(String slug);
}
