package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.AbstractPostgresIT;
import com.cosmocats.intergalacticmarket.exception.CategoryNotFoundException;
import com.cosmocats.intergalacticmarket.mapper.CategoryEntityMapperImpl;
import com.cosmocats.intergalacticmarket.mapper.ProductEntityMapperImpl;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.model.ProductPage;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ImportAutoConfiguration(LiquibaseAutoConfiguration.class)
@Import({JpaProductRepository.class, ProductEntityMapperImpl.class, CategoryEntityMapperImpl.class})
@DisplayName("JpaProductRepository with PostgreSQL")
class JpaProductRepositoryIT extends AbstractPostgresIT {

    private static final Category FOOD = new Category(UUID.fromString("00000000-0000-0000-0000-0000000000a1"), "Food");
    private static final Category TOYS = new Category(UUID.fromString("00000000-0000-0000-0000-0000000000a2"), "Toys");
    private static final UUID FIRST_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-00000000dead");

    @Autowired
    private JpaProductRepository productRepository;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private CategoryJpaRepository categoryJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void resetCatalog() {
        productJpaRepository.deleteAllInBatch();
        categoryJpaRepository.deleteAllInBatch();
        categoryJpaRepository.saveAll(List.of(
                new CategoryEntity(FOOD.getId(), FOOD.getName()),
                new CategoryEntity(TOYS.getId(), TOYS.getName())));
        flushAndClear();
    }

    @Test
    void shouldSaveAndFindProduct() {
        saveProduct(FIRST_ID, "Star Food", FOOD);

        Product found = productRepository.findById(FIRST_ID).orElseThrow();

        assertThat(found.getId()).isEqualTo(FIRST_ID);
        assertThat(found.getName()).isEqualTo("Star Food");
        assertThat(found.getPrice()).isEqualByComparingTo("10.50");
        assertThat(found.getCategory().getId()).isEqualTo(FOOD.getId());
        assertThat(found.getCategory().getName()).isEqualTo("Food");
    }

    @Test
    void shouldReturnEmptyWhenProductDoesNotExist() {
        assertThat(productRepository.findById(UNKNOWN_ID)).isEmpty();
    }

    @Test
    void shouldNotSaveProductWithUnknownCategory() {
        Product product = new Product(FIRST_ID, "Star Food", new BigDecimal("10.50"), new Category(UNKNOWN_ID, "Unknown"));

        assertThatThrownBy(() -> productRepository.save(product)).isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void shouldReturnPagesSortedById() {
        saveProduct(THIRD_ID, "Comet Post", FOOD);
        saveProduct(FIRST_ID, "Star Food", FOOD);
        saveProduct(SECOND_ID, "Galaxy Toy", TOYS);

        ProductPage firstPage = productRepository.findPage(0, 2);
        ProductPage lastPage = productRepository.findPage(1, 2);

        assertThat(firstPage.items()).extracting(Product::getId).containsExactly(FIRST_ID, SECOND_ID);
        assertThat(firstPage.totalElements()).isEqualTo(3);
        assertThat(lastPage.items()).extracting(Product::getId).containsExactly(THIRD_ID);
        assertThat(lastPage.totalElements()).isEqualTo(3);
    }

    @Test
    void shouldReturnEmptyPageWhenPageIsOutOfRange() {
        saveProduct(FIRST_ID, "Star Food", FOOD);

        ProductPage page = productRepository.findPage(5, 2);

        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void shouldNotOverflowOffsetForHugePageNumber() {
        saveProduct(FIRST_ID, "Star Food", FOOD);

        ProductPage page = productRepository.findPage(Integer.MAX_VALUE, 100);

        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void shouldUpdateProduct() {
        saveProduct(FIRST_ID, "Star Food", FOOD);

        productRepository.update(FIRST_ID, new Product(FIRST_ID, "Galaxy Toy", new BigDecimal("20.00"), TOYS));
        flushAndClear();

        Product updated = productRepository.findById(FIRST_ID).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Galaxy Toy");
        assertThat(updated.getPrice()).isEqualByComparingTo("20.00");
        assertThat(updated.getCategory().getId()).isEqualTo(TOYS.getId());
    }

    @Test
    void shouldReturnEmptyWhenUpdatingUnknownProduct() {
        Product product = new Product(UNKNOWN_ID, "Star Food", new BigDecimal("10.50"), FOOD);

        assertThat(productRepository.update(UNKNOWN_ID, product)).isEmpty();
        assertThat(productJpaRepository.count()).isZero();
    }

    @Test
    void shouldDeleteProduct() {
        saveProduct(FIRST_ID, "Star Food", FOOD);

        productRepository.deleteById(FIRST_ID);
        flushAndClear();

        assertThat(productRepository.findById(FIRST_ID)).isEmpty();
    }

    @Test
    void shouldRejectDuplicateNameInSameCategory() {
        saveProduct(FIRST_ID, "Star Food", FOOD);
        productRepository.save(new Product(SECOND_ID, "Star Food", new BigDecimal("12.00"), FOOD));

        assertThatThrownBy(() -> productJpaRepository.flush())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_product_category_name");
    }

    @Test
    void shouldAllowSameNameInDifferentCategories() {
        saveProduct(FIRST_ID, "Star Food", FOOD);
        saveProduct(SECOND_ID, "Star Food", TOYS);

        assertThat(productJpaRepository.count()).isEqualTo(2);
    }

    private void saveProduct(UUID id, String name, Category category) {
        productRepository.save(new Product(id, name, new BigDecimal("10.50"), category));
        flushAndClear();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
