package com.dressup.service;

import com.dressup.dto.*;
import com.dressup.entity.ClothingCategory;
import com.dressup.entity.ClothingItem;
import com.dressup.entity.UserPreferences;
import com.dressup.repository.ClothingCategoryRepository;
import com.dressup.repository.ClothingItemRepository;
import com.dressup.repository.UserPreferencesRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GeminiAiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiAiService.class);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final ClothingCategoryRepository categoryRepository;
    private final ClothingItemRepository clothingItemRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final DtoMapper dtoMapper;
    private final JsonListCodec jsonListCodec;

    public GeminiAiService(
            @Value("${dressup.gemini.api-key:}") String apiKey,
            @Value("${dressup.gemini.model:gemini-2.5-flash}") String model,
            @Value("${dressup.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            HttpClient httpClient,
            ObjectMapper objectMapper,
            ClothingCategoryRepository categoryRepository,
            ClothingItemRepository clothingItemRepository,
            UserPreferencesRepository preferencesRepository,
            DtoMapper dtoMapper,
            JsonListCodec jsonListCodec) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model != null ? model.trim() : "gemini-2.5-flash";
        this.baseUrl = baseUrl != null ? baseUrl.trim() : "https://generativelanguage.googleapis.com/v1beta";
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.categoryRepository = categoryRepository;
        this.clothingItemRepository = clothingItemRepository;
        this.preferencesRepository = preferencesRepository;
        this.dtoMapper = dtoMapper;
        this.jsonListCodec = jsonListCodec;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !apiKey.startsWith("YOUR_");
    }

    public AiAnalyzeClothingResponse analyzeClothingImage(byte[] imageBytes, String mimeType) {
        List<ClothingCategory> categories = categoryRepository.findAllByOrderByDisplayOrderAsc();
        String categoryNames = categories.stream().map(ClothingCategory::getName).collect(Collectors.joining(", "));
        String dominantColourFromPixels = detectDominantColourName(imageBytes);

        if (!isConfigured()) {
            ClothingCategory defaultCat = categories.isEmpty() ? null : categories.get(0);
            return new AiAnalyzeClothingResponse(
                    false,
                    "DEMO_PIXEL_FALLBACK",
                    "Gemini AI key (GEMINI_API_KEY) is not configured. Detected dominant colour from image pixels; please confirm category and item details manually.",
                    dominantColourFromPixels + " Wardrobe Piece",
                    defaultCat != null ? defaultCat.getId() : null,
                    defaultCat != null ? defaultCat.getName() : "Tops",
                    dominantColourFromPixels,
                    List.of(dominantColourFromPixels),
                    List.of("All Season"),
                    List.of("Casual"),
                    List.of("wardrobe")
            );
        }

        try {
            String prompt = """
                    Analyze this clothing or fashion accessory photo for a digital wardrobe app.
                    Choose the single best category from this exact list: [%s].
                    Return ONLY a JSON object with fields:
                    - suggestedName (concise 2-5 word fashion item title, e.g. "Blush Linen Wrap Top")
                    - suggestedCategoryName (must match one of the provided categories exactly)
                    - primaryColour (e.g. "Blush Pink", "Ivory", "Navy", "Lavender")
                    - detectedColours (array of 1-3 colour names)
                    - suggestedSeasons (array from ["Spring", "Summer", "Autumn", "Winter", "All Season"])
                    - suggestedOccasions (array from ["Casual", "Work", "Brunch", "Date Night", "Party", "Formal", "Travel"])
                    - suggestedTags (array of 2-5 short style tags)
                    """.formatted(categoryNames);

            Map<String, Object> inlineData = Map.of(
                    "mime_type", mimeType != null ? mimeType : "image/jpeg",
                    "data", Base64.getEncoder().encodeToString(imageBytes)
            );
            Map<String, Object> payload = Map.of(
                    "contents", List.of(Map.of(
                            "parts", List.of(
                                    Map.of("text", prompt),
                                    Map.of("inline_data", inlineData)
                            )
                    )),
                    "generationConfig", Map.of(
                            "responseMimeType", "application/json",
                            "temperature", 0.2
                    )
            );

            JsonNode resultJson = callGemini(payload);
            String catName = resultJson.path("suggestedCategoryName").asText("Tops");
            ClothingCategory matchedCategory = matchCategory(categories, catName);

            List<String> colours = readStringList(resultJson.path("detectedColours"));
            String primaryColour = resultJson.path("primaryColour").asText(
                    colours.isEmpty() ? dominantColourFromPixels : colours.get(0));
            if (colours.isEmpty()) {
                colours = List.of(primaryColour);
            }

            return new AiAnalyzeClothingResponse(
                    true,
                    "GEMINI_AI",
                    "Analyzed with Gemini (" + model + ").",
                    resultJson.path("suggestedName").asText(primaryColour + " " + matchedCategory.getName()),
                    matchedCategory.getId(),
                    matchedCategory.getName(),
                    primaryColour,
                    colours,
                    defaultIfEmpty(readStringList(resultJson.path("suggestedSeasons")), List.of("All Season")),
                    defaultIfEmpty(readStringList(resultJson.path("suggestedOccasions")), List.of("Casual")),
                    defaultIfEmpty(readStringList(resultJson.path("suggestedTags")), List.of("chic"))
            );
        } catch (Exception ex) {
            log.warn("Gemini clothing analysis failed ({}), using pixel fallback.", ex.getMessage());
            ClothingCategory defaultCat = categories.isEmpty() ? null : categories.get(0);
            return new AiAnalyzeClothingResponse(
                    false,
                    "FALLBACK",
                    "Gemini AI request failed (" + ex.getMessage() + "). Detected colour from image pixels instead.",
                    dominantColourFromPixels + " Wardrobe Piece",
                    defaultCat != null ? defaultCat.getId() : null,
                    defaultCat != null ? defaultCat.getName() : "Tops",
                    dominantColourFromPixels,
                    List.of(dominantColourFromPixels),
                    List.of("All Season"),
                    List.of("Casual"),
                    List.of("wardrobe")
            );
        }
    }

    public AiRecommendationResponse recommendOutfits(Long userId, AiRecommendationRequest request) {
        List<ClothingItem> wardrobe = clothingItemRepository.findByUserIdOrderByCreatedAtDesc(userId);
        UserPreferences prefs = preferencesRepository.findByUserId(userId).orElse(null);

        if (wardrobe.isEmpty()) {
            return new AiRecommendationResponse(
                    isConfigured(),
                    isConfigured() ? "EMPTY_WARDROBE" : "DEMO",
                    isConfigured()
                            ? "Your wardrobe is empty. Upload a few garments first so Gemini can style outfits from your real clothes."
                            : "GEMINI_API_KEY is not configured and your wardrobe has no items yet. Showing sample styling inspiration in Demo Mode.",
                    buildSampleDemoSuggestions(request)
            );
        }

        if (!isConfigured()) {
            return new AiRecommendationResponse(
                    false,
                    "DEMO",
                    "GEMINI_API_KEY is not configured in .env. Showing Demo Mode outfit pairings built from your wardrobe items.",
                    buildWardrobeDemoSuggestions(wardrobe, request)
            );
        }

        try {
            List<Map<String, Object>> catalog = wardrobe.stream().limit(60).map(item -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", item.getId());
                m.put("name", item.getName());
                m.put("category", item.getCategory().getName());
                m.put("colour", item.getPrimaryColour());
                m.put("seasons", jsonListCodec.fromJson(item.getSeasonsJson()));
                m.put("occasions", jsonListCodec.fromJson(item.getOccasionsJson()));
                m.put("tags", jsonListCodec.fromJson(item.getTagsJson()));
                return m;
            }).toList();

            String prefsText = prefs == null ? "None" : "Preferred styles: " + prefs.getPreferredStyles()
                    + ", Favourite colours: " + prefs.getFavouriteColours();

            String prompt = """
                    You are DRESSUP's personal fashion stylist.
                    Create 3 cohesive outfit recommendations using ONLY the clothing item IDs from the user's wardrobe JSON below.
                    User Request:
                    - Occasion: %s
                    - Weather: %s
                    - Preferred Style: %s
                    - Colour Preference: %s
                    - Budget for optional extras: %s
                    - Formality Level: %s
                    User Profile Preferences: %s

                    User Wardrobe Items:
                    %s

                    Return ONLY a JSON object with a single array field "suggestions" containing up to 3 objects, each with:
                    - title (editorial outfit title)
                    - occasion (string)
                    - styleSummary (short 1-sentence mood summary)
                    - reasoning (why the colour palette, silhouettes, weather, and occasion work together)
                    - clothingItemIds (array of numeric item IDs strictly from the User Wardrobe Items list)
                    - suggestedAccessories (array of 2-3 matching accessory ideas)
                    - alternativeTip (1 concise swap or layering alternative)
                    """.formatted(
                    safeText(request.occasion(), "Everyday Chic"),
                    safeText(request.weather(), "Mild & Sunny"),
                    safeText(request.preferredStyle(), "Modern Editorial"),
                    safeText(request.colourPreference(), "Balanced Palette"),
                    safeText(request.budget(), "Flexible"),
                    safeText(request.formalityLevel(), "Smart Casual"),
                    prefsText,
                    objectMapper.writeValueAsString(catalog)
            );

            Map<String, Object> payload = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of(
                            "responseMimeType", "application/json",
                            "temperature", 0.5
                    )
            );

            JsonNode resultJson = callGemini(payload);
            Map<Long, ClothingItemDto> itemMap = wardrobe.stream()
                    .collect(Collectors.toMap(ClothingItem::getId, dtoMapper::toClothingItemDto, (a, b) -> a));

            List<AiOutfitSuggestionDto> suggestions = new ArrayList<>();
            JsonNode arr = resultJson.path("suggestions");
            if (arr.isArray()) {
                for (JsonNode node : arr) {
                    List<Long> ids = new ArrayList<>();
                    List<ClothingItemDto> matched = new ArrayList<>();
                    if (node.path("clothingItemIds").isArray()) {
                        for (JsonNode idNode : node.path("clothingItemIds")) {
                            long id = idNode.asLong(-1);
                            if (itemMap.containsKey(id) && !ids.contains(id)) {
                                ids.add(id);
                                matched.add(itemMap.get(id));
                            }
                        }
                    }
                    if (!matched.isEmpty()) {
                        suggestions.add(new AiOutfitSuggestionDto(
                                node.path("title").asText("Curated Look"),
                                node.path("occasion").asText(safeText(request.occasion(), "Casual")),
                                node.path("styleSummary").asText("Effortless balanced silhouette."),
                                node.path("reasoning").asText("Balanced proportions and complementary tones."),
                                ids,
                                matched,
                                defaultIfEmpty(readStringList(node.path("suggestedAccessories")), List.of("Minimalist gold hoops", "Structured tote")),
                                node.path("alternativeTip").asText("Swap footwear for a sleeker evening transition.")
                        ));
                    }
                }
            }

            if (suggestions.isEmpty()) {
                suggestions = buildWardrobeDemoSuggestions(wardrobe, request);
            }

            return new AiRecommendationResponse(
                    true,
                    "GEMINI_AI",
                    "Personalized looks generated by Gemini (" + model + ") using your real wardrobe.",
                    suggestions
            );
        } catch (Exception ex) {
            log.warn("Gemini recommendations failed ({}), falling back to demo suggestions.", ex.getMessage());
            return new AiRecommendationResponse(
                    false,
                    "DEMO_FALLBACK",
                    "Gemini AI request failed (" + ex.getMessage() + "). Showing Demo Mode pairings from your wardrobe.",
                    buildWardrobeDemoSuggestions(wardrobe, request)
            );
        }
    }

    private JsonNode callGemini(Map<String, Object> payload) throws Exception {
        String endpoint = baseUrl + "/models/" + model + ":generateContent?key=" + apiKey;
        String body = objectMapper.writeValueAsString(payload);

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(35))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String rawText = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (rawText.isBlank()) {
            throw new IllegalStateException("Empty Gemini response");
        }
        String cleaned = stripCodeFences(rawText);
        return objectMapper.readTree(cleaned);
    }

    private String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private List<AiOutfitSuggestionDto> buildWardrobeDemoSuggestions(List<ClothingItem> wardrobe, AiRecommendationRequest req) {
        String occ = safeText(req.occasion(), "Smart Casual");
        String weather = safeText(req.weather(), "Mild");
        String style = safeText(req.preferredStyle(), "Editorial Chic");

        List<ClothingItem> tops = wardrobe.stream()
                .filter(i -> List.of("Tops", "T-shirts", "Shirts", "Dresses").contains(i.getCategory().getName()))
                .toList();
        List<ClothingItem> bottoms = wardrobe.stream()
                .filter(i -> List.of("Trousers", "Jeans", "Shorts", "Skirts").contains(i.getCategory().getName()))
                .toList();
        List<ClothingItem> layers = wardrobe.stream()
                .filter(i -> List.of("Jackets", "Shoes", "Bags", "Accessories").contains(i.getCategory().getName()))
                .toList();

        List<ClothingItem> pick = new ArrayList<>();
        if (!tops.isEmpty()) pick.add(tops.get(0));
        if (!bottoms.isEmpty() && (tops.isEmpty() || !"Dresses".equals(tops.get(0).getCategory().getName()))) {
            pick.add(bottoms.get(0));
        }
        if (!layers.isEmpty()) pick.add(layers.get(0));
        if (pick.isEmpty()) {
            pick.addAll(wardrobe.stream().limit(3).toList());
        }

        List<ClothingItemDto> matched = pick.stream().map(dtoMapper::toClothingItemDto).toList();
        List<Long> ids = matched.stream().map(ClothingItemDto::id).toList();

        AiOutfitSuggestionDto primary = new AiOutfitSuggestionDto(
                style + " " + occ + " Edit",
                occ,
                "Demo pairing curated from your existing wardrobe for " + weather.toLowerCase() + " weather.",
                "Combines your " + matched.stream().map(ClothingItemDto::name).collect(Collectors.joining(" + "))
                        + " to create a balanced silhouette suited for " + occ.toLowerCase() + ".",
                ids,
                matched,
                List.of("Pearl or gold hoop earrings", "Structured crossbody bag", "Low-profile loafers or ankle boots"),
                "Layer a lightweight jacket or swap shoes to shift from daytime to evening."
        );

        if (wardrobe.size() > 3) {
            List<ClothingItemDto> altItems = wardrobe.stream().skip(Math.max(0, wardrobe.size() - 3))
                    .limit(3).map(dtoMapper::toClothingItemDto).toList();
            AiOutfitSuggestionDto secondary = new AiOutfitSuggestionDto(
                    "Off-Duty Soft Palette Mix",
                    occ,
                    "Relaxed alternative combination from your closet.",
                    "Pairs contrasting textures across your saved pieces while respecting your "
                            + safeText(req.colourPreference(), "neutral and pastel") + " palette.",
                    altItems.stream().map(ClothingItemDto::id).toList(),
                    altItems,
                    List.of("Tortoiseshell sunglasses", "Canvas or leather mini tote"),
                    "Add a belt or scarf in your favourite accent colour to tie the look together."
            );
            return List.of(primary, secondary);
        }

        return List.of(primary);
    }

    private List<AiOutfitSuggestionDto> buildSampleDemoSuggestions(AiRecommendationRequest req) {
        String occ = safeText(req.occasion(), "Weekend Brunch");
        String weather = safeText(req.weather(), "Sunny 22°C");
        return List.of(
                new AiOutfitSuggestionDto(
                        "Rosewater Tailored Edit (Sample)",
                        occ,
                        "Sample editorial look — upload wardrobe pieces to generate personal pairings.",
                        "Designed for " + occ + " in " + weather + " weather: soft blush tailoring paired with cream trousers balances structure and ease.",
                        List.of(),
                        List.of(),
                        List.of("Cream leather shoulder bag", "Sculptural gold studs", "Strappy kitten heels"),
                        "Once you upload tops, bottoms, and shoes in My Wardrobe, DRESSUP will match your actual garments."
                )
        );
    }

    private ClothingCategory matchCategory(List<ClothingCategory> categories, String target) {
        return categories.stream()
                .filter(c -> c.getName().equalsIgnoreCase(target) || c.getSlug().equalsIgnoreCase(target))
                .findFirst()
                .orElse(categories.isEmpty() ? null : categories.get(0));
    }

    private List<String> readStringList(JsonNode node) {
        if (node == null || !node.isArray()) return List.of();
        List<String> out = new ArrayList<>();
        for (JsonNode item : node) {
            String val = item.asText("").trim();
            if (!val.isEmpty()) out.add(val);
        }
        return out;
    }

    private List<String> defaultIfEmpty(List<String> list, List<String> fallback) {
        return list == null || list.isEmpty() ? fallback : list;
    }

    private String safeText(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private String detectDominantColourName(byte[] imageBytes) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (img == null) return "Neutral";

            long rSum = 0, gSum = 0, bSum = 0, count = 0;
            int stepX = Math.max(1, img.getWidth() / 20);
            int stepY = Math.max(1, img.getHeight() / 20);
            int startX = img.getWidth() / 4;
            int endX = Math.max(startX + 1, (img.getWidth() * 3) / 4);
            int startY = img.getHeight() / 4;
            int endY = Math.max(startY + 1, (img.getHeight() * 3) / 4);

            for (int x = startX; x < endX; x += stepX) {
                for (int y = startY; y < endY; y += stepY) {
                    int argb = img.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xFF;
                    if (alpha < 128) continue;
                    rSum += (argb >> 16) & 0xFF;
                    gSum += (argb >> 8) & 0xFF;
                    bSum += argb & 0xFF;
                    count++;
                }
            }
            if (count == 0) return "Cream";
            int r = (int) (rSum / count);
            int g = (int) (gSum / count);
            int b = (int) (bSum / count);
            return mapRgbToFashionColour(r, g, b);
        } catch (Exception ex) {
            return "Neutral";
        }
    }

    private String mapRgbToFashionColour(int r, int g, int b) {
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        int diff = max - min;
        if (max < 55) return "Black";
        if (min > 215 && diff < 25) return "Ivory";
        if (diff < 22) return max > 150 ? "Soft Grey" : "Charcoal";
        if (r >= g && r >= b) {
            if (b > g + 15) return r > 190 ? "Blush Pink" : "Berry";
            if (g > 150 && b < 130) return "Butter Yellow";
            if (g > 110) return "Peach";
            return "Crimson";
        }
        if (b >= r && b >= g) {
            if (r > g + 15) return "Lavender";
            return max > 150 ? "Sky Blue" : "Navy";
        }
        return max > 150 ? "Sage" : "Emerald";
    }
}
