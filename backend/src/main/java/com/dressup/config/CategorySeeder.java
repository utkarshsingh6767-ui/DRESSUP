package com.dressup.config;

import com.dressup.entity.ClothingCategory;
import com.dressup.repository.ClothingCategoryRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CategorySeeder implements CommandLineRunner {

    private record CategorySeed(String name, String slug, String iconName, int order) {}

    private static final List<CategorySeed> DEFAULT_CATEGORIES = List.of(
            new CategorySeed("Tops", "tops", "shirt-outline", 1),
            new CategorySeed("T-shirts", "t-shirts", "shirt-outline", 2),
            new CategorySeed("Shirts", "shirts", "shirt-outline", 3),
            new CategorySeed("Trousers", "trousers", "walk-outline", 4),
            new CategorySeed("Jeans", "jeans", "walk-outline", 5),
            new CategorySeed("Shorts", "shorts", "sunny-outline", 6),
            new CategorySeed("Dresses", "dresses", "sparkles-outline", 7),
            new CategorySeed("Skirts", "skirts", "flower-outline", 8),
            new CategorySeed("Jackets", "jackets", "layers-outline", 9),
            new CategorySeed("Shoes", "shoes", "footsteps-outline", 10),
            new CategorySeed("Accessories", "accessories", "diamond-outline", 11),
            new CategorySeed("Bags", "bags", "bag-handle-outline", 12)
    );

    private final ClothingCategoryRepository categoryRepository;

    public CategorySeeder(ClothingCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(String... args) {
        for (CategorySeed seed : DEFAULT_CATEGORIES) {
            if (categoryRepository.findBySlugIgnoreCase(seed.slug()).isEmpty()) {
                ClothingCategory category = new ClothingCategory();
                category.setName(seed.name());
                category.setSlug(seed.slug());
                category.setIconName(seed.iconName());
                category.setDisplayOrder(seed.order());
                categoryRepository.save(category);
            }
        }
    }
}
