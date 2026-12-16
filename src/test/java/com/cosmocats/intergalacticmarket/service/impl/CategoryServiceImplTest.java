package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.exception.CategoryNotFoundException;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.repository.CategoryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryServiceImpl unit tests")
class CategoryServiceImplTest {

    private static final Category FOOD = new Category(UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01"), "Food");
    private static final Category TOYS = new Category(UUID.fromString("a1d4e6f8-2b3c-4d5e-8f90-1a2b3c4d5e02"), "Toys");

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void shouldReturnAllCategoriesFromRepository() {
        when(categoryRepository.findAll()).thenReturn(List.of(FOOD, TOYS));

        assertThat(categoryService.getAllCategories()).containsExactly(FOOD, TOYS);
    }

    @Test
    void shouldReturnCategoryWhenItExists() {
        when(categoryRepository.findById(FOOD.getId())).thenReturn(Optional.of(FOOD));

        assertThat(categoryService.getCategoryById(FOOD.getId())).isSameAs(FOOD);
    }

    @Test
    void shouldThrowCategoryNotFoundWhenCategoryDoesNotExist() {
        UUID missingId = UUID.fromString("00000000-0000-0000-0000-00000000dead");
        when(categoryRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategoryById(missingId))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }
}
