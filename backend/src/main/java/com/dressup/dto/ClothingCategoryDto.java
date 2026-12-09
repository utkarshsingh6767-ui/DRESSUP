package com.dressup.dto;

public record ClothingCategoryDto(
        Long id,
        String name,
        String slug,
        String iconName,
        int displayOrder
) {}
