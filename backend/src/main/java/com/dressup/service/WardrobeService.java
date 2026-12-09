package com.dressup.service;

import com.dressup.dto.*;
import com.dressup.entity.*;
import com.dressup.exception.BadRequestException;
import com.dressup.exception.ResourceNotFoundException;
import com.dressup.repository.*;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class WardrobeService {

    private final ClothingItemRepository clothingItemRepository;
    private final ClothingCategoryRepository categoryRepository;
    private final UploadedImageRepository uploadedImageRepository;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorageService;
    private final BackgroundRemovalService backgroundRemovalService;
    private final GeminiAiService geminiAiService;
    private final JsonListCodec jsonListCodec;
    private final DtoMapper dtoMapper;

    public WardrobeService(
            ClothingItemRepository clothingItemRepository,
            ClothingCategoryRepository categoryRepository,
            UploadedImageRepository uploadedImageRepository,
            UserRepository userRepository,
            ImageStorageService imageStorageService,
            BackgroundRemovalService backgroundRemovalService,
            GeminiAiService geminiAiService,
            JsonListCodec jsonListCodec,
            DtoMapper dtoMapper) {
        this.clothingItemRepository = clothingItemRepository;
        this.categoryRepository = categoryRepository;
        this.uploadedImageRepository = uploadedImageRepository;
        this.userRepository = userRepository;
        this.imageStorageService = imageStorageService;
        this.backgroundRemovalService = backgroundRemovalService;
        this.geminiAiService = geminiAiService;
        this.jsonListCodec = jsonListCodec;
        this.dtoMapper = dtoMapper;
    }

    @Transactional(readOnly = true)
    public List<ClothingCategoryDto> getCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(dtoMapper::toCategoryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClothingItemDto> listWardrobe(
            Long userId,
            String search,
            Long categoryId,
            String colour,
            String season,
            String occasion) {
        List<ClothingItem> items = clothingItemRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return items.stream()
                .filter(item -> categoryId == null || item.getCategory().getId().equals(categoryId))
                .filter(item -> matchesText(item, search))
                .filter(item -> matchesListField(item.getPrimaryColour(), item.getColoursJson(), colour))
                .filter(item -> matchesListField(null, item.getSeasonsJson(), season))
                .filter(item -> matchesListField(null, item.getOccasionsJson(), occasion))
                .map(dtoMapper::toClothingItemDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClothingItemDto getItem(Long userId, Long itemId) {
        ClothingItem item = clothingItemRepository.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Clothing item not found."));
        return dtoMapper.toClothingItemDto(item);
    }

    @Transactional
    public ClothingItemDto createItem(
            Long userId,
            MultipartFile file,
            String name,
            Long categoryId,
            String brand,
            String primaryColour,
            List<String> colours,
            List<String> seasons,
            List<String> occasions,
            List<String> tags,
            String notes,
            boolean autoAnalyze) {
        imageStorageService.validateImageFile(file);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Could not read uploaded image.");
        }

        UploadedImage uploadedImage = saveAndProcessImage(user, fileBytes, file.getContentType(), file.getOriginalFilename());

        AiAnalyzeClothingResponse aiResult = null;
        if (autoAnalyze) {
            aiResult = geminiAiService.analyzeClothingImage(fileBytes, file.getContentType());
        }

        ClothingCategory category = resolveCategory(categoryId, aiResult);
        String resolvedName = (name != null && !name.isBlank())
                ? name.trim()
                : (aiResult != null ? aiResult.suggestedName() : "Wardrobe " + category.getName());

        String resolvedPrimaryColour = (primaryColour != null && !primaryColour.isBlank())
                ? primaryColour.trim()
                : (aiResult != null ? aiResult.primaryColour() : null);

        List<String> resolvedColours = (colours != null && !colours.isEmpty())
                ? colours
                : (aiResult != null ? aiResult.detectedColours() : List.of());

        List<String> resolvedSeasons = (seasons != null && !seasons.isEmpty())
                ? seasons
                : (aiResult != null ? aiResult.suggestedSeasons() : List.of());

        List<String> resolvedOccasions = (occasions != null && !occasions.isEmpty())
                ? occasions
                : (aiResult != null ? aiResult.suggestedOccasions() : List.of());

        List<String> resolvedTags = (tags != null && !tags.isEmpty())
                ? tags
                : (aiResult != null ? aiResult.suggestedTags() : List.of());

        ClothingItem item = new ClothingItem();
        item.setUser(user);
        item.setCategory(category);
        item.setUploadedImage(uploadedImage);
        item.setName(resolvedName);
        item.setBrand(trimToNull(brand));
        item.setPrimaryColour(resolvedPrimaryColour);
        item.setColoursJson(jsonListCodec.toJson(resolvedColours));
        item.setSeasonsJson(jsonListCodec.toJson(resolvedSeasons));
        item.setOccasionsJson(jsonListCodec.toJson(resolvedOccasions));
        item.setTagsJson(jsonListCodec.toJson(resolvedTags));
        item.setOriginalImageUrl(uploadedImage.getOriginalUrl());
        item.setImageUrl(uploadedImage.getProcessedUrl() != null
                ? uploadedImage.getProcessedUrl()
                : uploadedImage.getOriginalUrl());
        item.setBackgroundRemoved(uploadedImage.isBackgroundRemoved());
        item.setAiDetected(aiResult != null && aiResult.aiConfigured());
        item.setNotes(trimToNull(notes));

        ClothingItem saved = clothingItemRepository.save(item);
        return dtoMapper.toClothingItemDto(saved);
    }

    @Transactional
    public ClothingItemDto updateItem(Long userId, Long itemId, ClothingItemUpdateRequest req) {
        ClothingItem item = clothingItemRepository.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Clothing item not found."));

        if (req.name() != null && !req.name().isBlank()) {
            item.setName(req.name().trim());
        }
        if (req.categoryId() != null) {
            ClothingCategory cat = categoryRepository.findById(req.categoryId())
                    .orElseThrow(() -> new BadRequestException("Selected clothing category does not exist."));
            item.setCategory(cat);
        }
        if (req.brand() != null) {
            item.setBrand(trimToNull(req.brand()));
        }
        if (req.primaryColour() != null) {
            item.setPrimaryColour(trimToNull(req.primaryColour()));
        }
        if (req.colours() != null) {
            item.setColoursJson(jsonListCodec.toJson(req.colours()));
        }
        if (req.seasons() != null) {
            item.setSeasonsJson(jsonListCodec.toJson(req.seasons()));
        }
        if (req.occasions() != null) {
            item.setOccasionsJson(jsonListCodec.toJson(req.occasions()));
        }
        if (req.tags() != null) {
            item.setTagsJson(jsonListCodec.toJson(req.tags()));
        }
        if (req.notes() != null) {
            item.setNotes(trimToNull(req.notes()));
        }

        return dtoMapper.toClothingItemDto(clothingItemRepository.save(item));
    }

    @Transactional
    public ClothingItemDto replaceItemImage(Long userId, Long itemId, MultipartFile file) {
        imageStorageService.validateImageFile(file);
        ClothingItem item = clothingItemRepository.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Clothing item not found."));

        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Could not read uploaded image.");
        }

        UploadedImage uploadedImage = saveAndProcessImage(
                item.getUser(), fileBytes, file.getContentType(), file.getOriginalFilename());
        item.setUploadedImage(uploadedImage);
        item.setOriginalImageUrl(uploadedImage.getOriginalUrl());
        item.setImageUrl(uploadedImage.getProcessedUrl() != null
                ? uploadedImage.getProcessedUrl()
                : uploadedImage.getOriginalUrl());
        item.setBackgroundRemoved(uploadedImage.isBackgroundRemoved());

        return dtoMapper.toClothingItemDto(clothingItemRepository.save(item));
    }

    @Transactional
    public void deleteItem(Long userId, Long itemId) {
        ClothingItem item = clothingItemRepository.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Clothing item not found."));
        clothingItemRepository.delete(item);
    }

    private UploadedImage saveAndProcessImage(User user, byte[] bytes, String contentType, String originalFilename) {
        String mime = contentType != null ? contentType : "image/jpeg";
        ImageStorageService.StoredFile storedOriginal = imageStorageService.storeBytes(bytes, mime, "wardrobe", null);
        BackgroundRemovalService.RemovalResult removalResult = backgroundRemovalService.removeBackground(bytes, originalFilename);

        UploadedImage img = new UploadedImage();
        img.setUser(user);
        img.setOriginalUrl(storedOriginal.url());
        img.setStorageProvider(storedOriginal.provider());
        img.setCloudinaryPublicId(storedOriginal.publicId());
        img.setMimeType(mime);
        img.setFileSizeBytes(bytes.length);
        img.setBackgroundRemoved(removalResult.removed());
        img.setBackgroundRemovalStatus(removalResult.status());
        img.setBackgroundRemovalMessage(removalResult.message());
        if (removalResult.removed() && removalResult.processedFile() != null) {
            img.setProcessedUrl(removalResult.processedFile().url());
            img.setProcessedPublicId(removalResult.processedFile().publicId());
        }
        return uploadedImageRepository.save(img);
    }

    private ClothingCategory resolveCategory(Long categoryId, AiAnalyzeClothingResponse aiResult) {
        if (categoryId != null) {
            return categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new BadRequestException("Selected clothing category does not exist."));
        }
        if (aiResult != null && aiResult.suggestedCategoryId() != null) {
            return categoryRepository.findById(aiResult.suggestedCategoryId())
                    .orElseGet(() -> categoryRepository.findAllByOrderByDisplayOrderAsc().get(0));
        }
        return categoryRepository.findAllByOrderByDisplayOrderAsc().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Clothing categories are not initialized."));
    }

    private boolean matchesText(ClothingItem item, String search) {
        if (search == null || search.isBlank()) return true;
        String q = search.trim().toLowerCase(Locale.ROOT);
        return containsIgnoreCase(item.getName(), q)
                || containsIgnoreCase(item.getBrand(), q)
                || containsIgnoreCase(item.getPrimaryColour(), q)
                || containsIgnoreCase(item.getCategory().getName(), q)
                || containsIgnoreCase(item.getTagsJson(), q)
                || containsIgnoreCase(item.getNotes(), q);
    }

    private boolean matchesListField(String primary, String jsonList, String filter) {
        if (filter == null || filter.isBlank()) return true;
        String q = filter.trim().toLowerCase(Locale.ROOT);
        return containsIgnoreCase(primary, q) || containsIgnoreCase(jsonList, q);
    }

    private boolean containsIgnoreCase(String field, String q) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(q);
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
