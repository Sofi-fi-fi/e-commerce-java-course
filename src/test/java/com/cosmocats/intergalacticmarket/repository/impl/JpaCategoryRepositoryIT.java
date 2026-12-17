package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.AbstractPostgresIT;
import com.cosmocats.intergalacticmarket.mapper.CategoryEntityMapperImpl;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.CategoryJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ImportAutoConfiguration(LiquibaseAutoConfiguration.class)
@Import({JpaCategoryRepository.class, CategoryEntityMapperImpl.class})
@DisplayName("JpaCategoryRepository with PostgreSQL")
class JpaCategoryRepositoryIT extends AbstractPostgresIT {

    private static final UUID FOOD_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID TOYS_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a2");
    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-00000000dead");

    @Autowired
    private JpaCategoryRepository categoryRepository;

    @Autowired
    private CategoryJpaRepository categoryJpaRepository;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void clearCatalog() {
        productJpaRepository.deleteAllInBatch();
        categoryJpaRepository.deleteAllInBatch();
    }

    @Test
    void shouldSaveAndFindCategory() {
        categoryRepository.save(new Category(FOOD_ID, "Food"));
        flushAndClear();

        Category found = categoryRepository.findById(FOOD_ID).orElseThrow();

        assertThat(found.getId()).isEqualTo(FOOD_ID);
        assertThat(found.getName()).isEqualTo("Food");
    }

    @Test
    void shouldReturnEmptyWhenCategoryDoesNotExist() {
        assertThat(categoryRepository.findById(UNKNOWN_ID)).isEmpty();
    }

    @Test
    void shouldReturnCategoriesSortedByName() {
        categoryRepository.save(new Category(TOYS_ID, "Toys"));
        categoryRepository.save(new Category(FOOD_ID, "Food"));
        flushAndClear();

        assertThat(categoryRepository.findAll()).extracting(Category::getName).containsExactly("Food", "Toys");
    }

    @Test
    void shouldUpdateCategory() {
        categoryRepository.save(new Category(FOOD_ID, "Food"));
        flushAndClear();

        categoryRepository.update(FOOD_ID, new Category(null, "Cosmic Food"));
        flushAndClear();

        assertThat(categoryRepository.findById(FOOD_ID)).get().extracting(Category::getName).isEqualTo("Cosmic Food");
    }

    @Test
    void shouldReturnEmptyWhenUpdatingUnknownCategory() {
        assertThat(categoryRepository.update(UNKNOWN_ID, new Category(null, "Food"))).isEmpty();
    }

    @Test
    void shouldDeleteCategory() {
        categoryRepository.save(new Category(FOOD_ID, "Food"));
        flushAndClear();

        categoryRepository.deleteById(FOOD_ID);
        flushAndClear();

        assertThat(categoryRepository.findById(FOOD_ID)).isEmpty();
    }

    @Test
    void shouldIgnoreDeletionOfUnknownCategory() {
        categoryRepository.save(new Category(FOOD_ID, "Food"));
        flushAndClear();

        categoryRepository.deleteById(UNKNOWN_ID);
        flushAndClear();

        assertThat(categoryRepository.findAll()).hasSize(1);
    }

    @Test
    void shouldRejectDuplicateCategoryName() {
        categoryRepository.save(new Category(FOOD_ID, "Food"));
        categoryRepository.save(new Category(TOYS_ID, "Food"));

        assertThatThrownBy(() -> categoryJpaRepository.flush())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_category_name");
    }

    @Test
    void shouldRejectDeletionOfCategoryWithProducts() {
        CategoryEntity food = categoryJpaRepository.save(new CategoryEntity(FOOD_ID, "Food"));
        productJpaRepository.save(new ProductEntity(PRODUCT_ID, "Star Food", new BigDecimal("10.00"), food));
        flushAndClear();

        categoryRepository.deleteById(FOOD_ID);

        assertThatThrownBy(() -> categoryJpaRepository.flush())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_product_category");
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
