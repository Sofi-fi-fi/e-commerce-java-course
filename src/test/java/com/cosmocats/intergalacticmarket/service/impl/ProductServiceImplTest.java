package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.exception.CategoryNotFoundException;
import com.cosmocats.intergalacticmarket.exception.ProductNotFoundException;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.model.ProductPage;
import com.cosmocats.intergalacticmarket.repository.ProductRepository;
import com.cosmocats.intergalacticmarket.service.CategoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductServiceImpl unit tests")
class ProductServiceImplTest {

    private static final Category FOOD = new Category(UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01"), "Food");
    private static final UUID FIRST_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID MISSING_CATEGORY_ID = UUID.fromString("00000000-0000-0000-0000-00000000dead");

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private ProductServiceImpl productService;

    // ---------- getAllProducts ----------

    @Test
    void shouldReturnFirstPageSortedById() {
        when(productRepository.findAll()).thenReturn(List.of(product(THIRD_ID), product(FIRST_ID), product(SECOND_ID)));

        ProductPage page = productService.getAllProducts(0, 2);

        assertThat(page.items()).extracting(Product::getId).containsExactly(FIRST_ID, SECOND_ID);
        assertThat(page.totalElements()).isEqualTo(3);
    }

    @Test
    void shouldReturnRemainingProductsOnLastPage() {
        when(productRepository.findAll()).thenReturn(List.of(product(THIRD_ID), product(FIRST_ID), product(SECOND_ID)));

        ProductPage page = productService.getAllProducts(1, 2);

        assertThat(page.items()).extracting(Product::getId).containsExactly(THIRD_ID);
        assertThat(page.totalElements()).isEqualTo(3);
    }

    @Test
    void shouldReturnEmptyPageWhenPageIsOutOfRange() {
        when(productRepository.findAll()).thenReturn(List.of(product(FIRST_ID), product(SECOND_ID)));

        ProductPage page = productService.getAllProducts(5, 2);

        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(2);
    }

    @Test
    void shouldNotOverflowOffsetForHugePageNumber() {
        when(productRepository.findAll()).thenReturn(List.of(product(FIRST_ID)));

        ProductPage page = productService.getAllProducts(Integer.MAX_VALUE, 100);

        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void shouldReturnEmptyPageWhenThereAreNoProducts() {
        when(productRepository.findAll()).thenReturn(List.of());

        ProductPage page = productService.getAllProducts(0, 10);

        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isZero();
    }

    // ---------- getProductById ----------

    @Test
    void shouldReturnProductWhenItExists() {
        Product existing = product(FIRST_ID);
        when(productRepository.findById(FIRST_ID)).thenReturn(Optional.of(existing));

        assertThat(productService.getProductById(FIRST_ID)).isSameAs(existing);
    }

    @Test
    void shouldThrowProductNotFoundWhenProductDoesNotExist() {
        when(productRepository.findById(FIRST_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(FIRST_ID))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining(FIRST_ID.toString());
    }

    // ---------- createProduct ----------

    @Test
    void shouldCreateProductWithGeneratedIdAndResolvedCategory() {
        when(categoryService.getCategoryById(FOOD.getId())).thenReturn(FOOD);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product created = productService.createProduct(newProductData("Star Food", "10.00"), FOOD.getId());

        ArgumentCaptor<Product> savedCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(savedCaptor.capture());
        Product saved = savedCaptor.getValue();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Star Food");
        assertThat(saved.getPrice()).isEqualByComparingTo("10.00");
        assertThat(saved.getCategory()).isSameAs(FOOD);
        assertThat(created).isSameAs(saved);
    }

    @Test
    void shouldGenerateUniqueIdForEveryCreatedProduct() {
        when(categoryService.getCategoryById(FOOD.getId())).thenReturn(FOOD);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product first = productService.createProduct(newProductData("Star Food", "10.00"), FOOD.getId());
        Product second = productService.createProduct(newProductData("Star Food", "10.00"), FOOD.getId());

        assertThat(first.getId()).isNotEqualTo(second.getId());
    }

    @Test
    void shouldNotSaveProductWhenCategoryDoesNotExist() {
        when(categoryService.getCategoryById(MISSING_CATEGORY_ID)).thenThrow(new CategoryNotFoundException(MISSING_CATEGORY_ID));

        assertThatThrownBy(() -> productService.createProduct(newProductData("Star Food", "10.00"), MISSING_CATEGORY_ID))
                .isInstanceOf(CategoryNotFoundException.class);
        verifyNoInteractions(productRepository);
    }

    // ---------- updateProduct ----------

    @Test
    void shouldUpdateProductAndKeepItsId() {
        when(categoryService.getCategoryById(FOOD.getId())).thenReturn(FOOD);
        when(productRepository.update(eq(FIRST_ID), any(Product.class)))
                .thenAnswer(invocation -> Optional.of(invocation.getArgument(1)));

        Product updated = productService.updateProduct(FIRST_ID, newProductData("Comet Food", "20.00"), FOOD.getId());

        assertThat(updated.getId()).isEqualTo(FIRST_ID);
        assertThat(updated.getName()).isEqualTo("Comet Food");
        assertThat(updated.getPrice()).isEqualByComparingTo("20.00");
        assertThat(updated.getCategory()).isSameAs(FOOD);
    }

    @Test
    void shouldThrowProductNotFoundWhenUpdatingMissingProduct() {
        when(categoryService.getCategoryById(FOOD.getId())).thenReturn(FOOD);
        when(productRepository.update(eq(FIRST_ID), any(Product.class))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(FIRST_ID, newProductData("Comet Food", "20.00"), FOOD.getId()))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining(FIRST_ID.toString());
    }

    @Test
    void shouldNotUpdateProductWhenCategoryDoesNotExist() {
        when(categoryService.getCategoryById(MISSING_CATEGORY_ID)).thenThrow(new CategoryNotFoundException(MISSING_CATEGORY_ID));

        assertThatThrownBy(() -> productService.updateProduct(FIRST_ID, newProductData("Comet Food", "20.00"), MISSING_CATEGORY_ID))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(productRepository, never()).update(any(), any());
    }

    // ---------- deleteProductById ----------

    @Test
    void shouldDelegateDeletionToRepository() {
        productService.deleteProductById(FIRST_ID);

        verify(productRepository).deleteById(FIRST_ID);
    }

    private static Product product(UUID id) {
        return new Product(id, "Star Food " + id, new BigDecimal("10.00"), FOOD);
    }

    private static Product newProductData(String name, String price) {
        return new Product(null, name, new BigDecimal(price), null);
    }
}
