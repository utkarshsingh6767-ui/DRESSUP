package com.dressup.service;

import com.dressup.dto.ClothingItemDto;
import com.dressup.entity.ClothingCategory;
import com.dressup.entity.ClothingItem;
import com.dressup.exception.ResourceNotFoundException;
import com.dressup.repository.ClothingCategoryRepository;
import com.dressup.repository.ClothingItemRepository;
import com.dressup.repository.UploadedImageRepository;
import com.dressup.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WardrobeServiceTest {

    @Mock
    private ClothingItemRepository clothingItemRepository;
    @Mock
    private ClothingCategoryRepository categoryRepository;
    @Mock
    private UploadedImageRepository uploadedImageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ImageStorageService imageStorageService;
    @Mock
    private BackgroundRemovalService backgroundRemovalService;
    @Mock
    private GeminiAiService geminiAiService;

    private WardrobeService wardrobeService;

    @BeforeEach
    void setUp() {
        JsonListCodec codec = new JsonListCodec(new ObjectMapper());
        wardrobeService = new WardrobeService(
                clothingItemRepository,
                categoryRepository,
                uploadedImageRepository,
                userRepository,
                imageStorageService,
                backgroundRemovalService,
                geminiAiService,
                codec,
                new DtoMapper(codec)
        );
    }

    @Test
    void filtersWardrobeBySearchAndCategory() {
        ClothingCategory dresses = new ClothingCategory();
        dresses.setId(7L);
        dresses.setName("Dresses");
        dresses.setSlug("dresses");

        ClothingItem dress = new ClothingItem();
        dress.setId(101L);
        dress.setName("Lavender Slip Dress");
        dress.setCategory(dresses);
        dress.setPrimaryColour("Lavender");
        dress.setImageUrl("/api/uploads/dress.png");
        dress.setOriginalImageUrl("/api/uploads/dress.png");

        when(clothingItemRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(dress));

        List<ClothingItemDto> matched = wardrobeService.listWardrobe(1L, "lavender", 7L, null, null, null);
        assertThat(matched).hasSize(1);
        assertThat(matched.get(0).name()).isEqualTo("Lavender Slip Dress");

        List<ClothingItemDto> unmatched = wardrobeService.listWardrobe(1L, "denim", 7L, null, null, null);
        assertThat(unmatched).isEmpty();
    }

    @Test
    void throwsNotFoundWhenAccessingAnotherUsersItem() {
        when(clothingItemRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> wardrobeService.getItem(1L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
