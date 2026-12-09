package com.dressup.service;

import com.dressup.dto.AiRecommendationRequest;
import com.dressup.dto.AiRecommendationResponse;
import com.dressup.entity.ClothingCategory;
import com.dressup.entity.ClothingItem;
import com.dressup.repository.ClothingCategoryRepository;
import com.dressup.repository.ClothingItemRepository;
import com.dressup.repository.UserPreferencesRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeminiAiServiceTest {

    @Mock
    private ClothingCategoryRepository categoryRepository;
    @Mock
    private ClothingItemRepository clothingItemRepository;
    @Mock
    private UserPreferencesRepository preferencesRepository;
    @Mock
    private HttpClient httpClient;

    @Test
    void returnsHonestDemoModeWhenApiKeyIsMissing() {
        ObjectMapper mapper = new ObjectMapper();
        JsonListCodec codec = new JsonListCodec(mapper);
        DtoMapper dtoMapper = new DtoMapper(codec);
        GeminiAiService service = new GeminiAiService(
                "",
                "gemini-2.5-flash",
                "https://generativelanguage.googleapis.com/v1beta",
                httpClient,
                mapper,
                categoryRepository,
                clothingItemRepository,
                preferencesRepository,
                dtoMapper,
                codec
        );

        ClothingCategory topCat = new ClothingCategory();
        topCat.setId(1L);
        topCat.setName("Tops");
        topCat.setSlug("tops");

        ClothingItem item = new ClothingItem();
        item.setId(10L);
        item.setName("Blush Linen Top");
        item.setCategory(topCat);
        item.setPrimaryColour("Blush Pink");
        item.setImageUrl("/api/uploads/top.png");
        item.setOriginalImageUrl("/api/uploads/top.png");

        when(clothingItemRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(item));
        when(preferencesRepository.findByUserId(1L)).thenReturn(Optional.empty());

        AiRecommendationResponse res = service.recommendOutfits(
                1L,
                new AiRecommendationRequest("Brunch", "Sunny", "Modern", "Pink", "Flexible", "Smart Casual")
        );

        assertThat(res.aiConfigured()).isFalse();
        assertThat(res.mode()).isEqualTo("DEMO");
        assertThat(res.suggestions()).isNotEmpty();
        assertThat(res.suggestions().get(0).clothingItemIds()).containsExactly(10L);
    }
}
