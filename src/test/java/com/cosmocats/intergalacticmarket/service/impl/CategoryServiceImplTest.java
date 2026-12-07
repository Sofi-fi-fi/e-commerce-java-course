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

    private static final Category FOOD = new Category(UUID.randomUUID(), "Food");
    private static final Category TOYS = new Category(UUID.randomUUID(), "Toys");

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
        UUID missingId = UUID.randomUUID();
        when(categoryRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategoryById(missingId))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining(missingId.toString());
    }
}
