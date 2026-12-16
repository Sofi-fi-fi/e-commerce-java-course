package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.model.Category;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("InMemoryCategoryRepository")
class InMemoryCategoryRepositoryTest {

    private static final UUID SPACE_SUITS_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    private final InMemoryCategoryRepository categoryRepository = new InMemoryCategoryRepository();

    @Test
    void shouldStartWithSeededCategoriesInOrder() {
        assertThat(categoryRepository.findAll())
                .extracting(Category::getName)
                .containsExactly("Food", "Toys", "Furniture");
    }

    @Test
    void shouldFindSeededCategoryById() {
        assertThat(categoryRepository.findById(InMemoryCategoryRepository.FOOD_ID))
                .get()
                .extracting(Category::getName)
                .isEqualTo("Food");
    }

    @Test
    void shouldSaveNewCategory() {
        Category spaceSuits = new Category(SPACE_SUITS_ID, "Space Suits");

        Category saved = categoryRepository.save(spaceSuits);

        assertThat(saved).isSameAs(spaceSuits);
        assertThat(categoryRepository.findById(SPACE_SUITS_ID)).contains(spaceSuits);
        assertThat(categoryRepository.findAll()).hasSize(4);
    }

    @Test
    void shouldReplaceCategoryWithSameId() {
        categoryRepository.save(new Category(InMemoryCategoryRepository.FOOD_ID, "Cosmic Food"));

        assertThat(categoryRepository.findById(InMemoryCategoryRepository.FOOD_ID))
                .get()
                .extracting(Category::getName)
                .isEqualTo("Cosmic Food");
        assertThat(categoryRepository.findAll()).hasSize(3);
    }

    @Test
    void shouldDeleteCategoryById() {
        categoryRepository.deleteById(InMemoryCategoryRepository.TOYS_ID);

        assertThat(categoryRepository.findById(InMemoryCategoryRepository.TOYS_ID)).isEmpty();
        assertThat(categoryRepository.findAll()).extracting(Category::getName).containsExactly("Food", "Furniture");
    }
}
