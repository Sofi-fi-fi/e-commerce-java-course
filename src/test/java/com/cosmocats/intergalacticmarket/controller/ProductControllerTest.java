package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.exception.CategoryNotFoundException;
import com.cosmocats.intergalacticmarket.exception.ProductNotFoundException;
import com.cosmocats.intergalacticmarket.mapper.ProductMapperImpl;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.model.ProductPage;
import com.cosmocats.intergalacticmarket.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(ProductMapperImpl.class)
@DisplayName("ProductController: HTTP contract and request validation")
class ProductControllerTest {

    private static final String PRODUCTS_URL = "/api/v1/products";
    private static final String PRODUCT_URL = PRODUCTS_URL + "/{id}";
    private static final UUID PRODUCT_ID = UUID.fromString("7c9e6679-7425-40de-944b-e07fc1f90ae7");
    private static final UUID FOOD_ID = UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01");
    private static final Category FOOD = new Category(FOOD_ID, "Food");
    private static final String VALID_REQUEST = productRequestJson("Supernova Star Food", "25.50", FOOD_ID.toString());

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    // ---------- Positive scenarios ----------

    @Test
    void shouldReturnPageOfProductsWithPaginationMetadata() throws Exception {
        when(productService.getAllProducts(0, 2)).thenReturn(new ProductPage(List.of(supernovaStarFood()), 3));

        mockMvc.perform(get(PRODUCTS_URL).param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.content[0].categoryId").value(FOOD_ID.toString()))
                .andExpect(jsonPath("$.content[0].categoryName").value("Food"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void shouldUseDefaultPaginationWhenParamsAreMissing() throws Exception {
        when(productService.getAllProducts(0, 10)).thenReturn(new ProductPage(List.of(), 0));

        mockMvc.perform(get(PRODUCTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.hasNext").value(false));

        verify(productService).getAllProducts(0, 10);
    }

    @Test
    void shouldReturnProductById() throws Exception {
        when(productService.getProductById(PRODUCT_ID)).thenReturn(supernovaStarFood());

        mockMvc.perform(get(PRODUCT_URL, PRODUCT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.name").value("Supernova Star Food"))
                .andExpect(jsonPath("$.price").value(25.5))
                .andExpect(jsonPath("$.categoryName").value("Food"));
    }

    @Test
    void shouldCreateProductAndReturnLocationOfCreatedResource() throws Exception {
        when(productService.createProduct(any(Product.class), eq(FOOD_ID))).thenReturn(supernovaStarFood());

        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(PRODUCTS_URL + "/" + PRODUCT_ID)))
                .andExpect(jsonPath("$.id").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.categoryId").value(FOOD_ID.toString()));

        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(productService).createProduct(productCaptor.capture(), eq(FOOD_ID));
        assertThat(productCaptor.getValue().getId()).isNull();
        assertThat(productCaptor.getValue().getName()).isEqualTo("Supernova Star Food");
        assertThat(productCaptor.getValue().getPrice()).isEqualByComparingTo("25.50");
    }

    static Stream<Arguments> boundaryValidRequests() {
        String food = FOOD_ID.toString();
        return Stream.of(
                Arguments.of("minimal price 0.01", productRequestJson("Star Food", "0.01", food)),
                Arguments.of("maximal price 999999.99", productRequestJson("Star Food", "999999.99", food)),
                Arguments.of("shortest cosmic name", productRequestJson("Star", "10", food)),
                Arguments.of("name of exactly 100 chars", productRequestJson("Star " + "a".repeat(95), "10", food)),
                Arguments.of("cosmic word in upper case", productRequestJson("GALAXY BALL", "10", food))
        );
    }

    @ParameterizedTest(name = "POST accepts {0}")
    @MethodSource("boundaryValidRequests")
    void shouldAcceptBoundaryValidRequests(String scenario, String body) throws Exception {
        when(productService.createProduct(any(Product.class), eq(FOOD_ID))).thenReturn(supernovaStarFood());

        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldUpdateProduct() throws Exception {
        when(productService.updateProduct(eq(PRODUCT_ID), any(Product.class), eq(FOOD_ID))).thenReturn(supernovaStarFood());

        mockMvc.perform(put(PRODUCT_URL, PRODUCT_ID).contentType(APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PRODUCT_ID.toString()));
    }

    @Test
    void shouldReturnNoContentOnDelete() throws Exception {
        mockMvc.perform(delete(PRODUCT_URL, PRODUCT_ID))
                .andExpect(status().isNoContent());

        verify(productService).deleteProductById(PRODUCT_ID);
    }

    // ---------- Negative scenarios: bean validation of request body ----------

    static Stream<Arguments> invalidProductRequests() {
        String food = FOOD_ID.toString();
        return Stream.of(
                Arguments.of("name is missing", productRequestJson(null, "25.50", food), "name"),
                Arguments.of("name is blank", productRequestJson("   ", "25.50", food), "name"),
                Arguments.of("name is shorter than 3 chars", productRequestJson("St", "25.50", food), "name"),
                Arguments.of("name is longer than 100 chars", productRequestJson("Star " + "a".repeat(96), "25.50", food), "name"),
                Arguments.of("name has no cosmic word", productRequestJson("Simple cat food", "25.50", food), "name"),
                Arguments.of("cosmic word is only part of another word", productRequestJson("Mustard", "25.50", food), "name"),
                Arguments.of("price is missing", productRequestJson("Star Food", null, food), "price"),
                Arguments.of("price is zero", productRequestJson("Star Food", "0", food), "price"),
                Arguments.of("price is negative", productRequestJson("Star Food", "-1.00", food), "price"),
                Arguments.of("price is above maximum", productRequestJson("Star Food", "1000000.00", food), "price"),
                Arguments.of("price has more than 2 decimals", productRequestJson("Star Food", "10.999", food), "price"),
                Arguments.of("categoryId is missing", productRequestJson("Star Food", "25.50", null), "categoryId")
        );
    }

    @ParameterizedTest(name = "POST returns 400 when {0}")
    @MethodSource("invalidProductRequests")
    void shouldRejectInvalidProductOnCreate(String scenario, String body, String invalidField) throws Exception {
        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors[*].field", hasItem(invalidField)));

        verifyNoInteractions(productService);
    }

    @ParameterizedTest(name = "PUT returns 400 when {0}")
    @MethodSource("invalidProductRequests")
    void shouldRejectInvalidProductOnUpdate(String scenario, String body, String invalidField) throws Exception {
        mockMvc.perform(put(PRODUCT_URL, PRODUCT_ID).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem(invalidField)));

        verifyNoInteractions(productService);
    }

    @Test
    void shouldExplainCosmicWordRuleInValidationMessage() throws Exception {
        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON)
                        .content(productRequestJson("Costar mug", "10", FOOD_ID.toString())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value(containsString("cosmic word")));
    }

    @Test
    void shouldReturnAllInvalidFieldsAtOnce() throws Exception {
        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON).content(productRequestJson(null, null, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("name")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("price")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("categoryId")));
    }

    // ---------- Negative scenarios: unreadable body, path and query params ----------

    static Stream<Arguments> unreadableProductRequests() {
        return Stream.of(
                Arguments.of("body is not valid JSON", "{\"name\": \"Star Food\", "),
                Arguments.of("categoryId is not a UUID", productRequestJson("Star Food", "25.50", "not-a-uuid")),
                Arguments.of("price is not a number", productRequestJson("Star Food", "\"cheap\"", FOOD_ID.toString())),
                Arguments.of("body is empty", "")
        );
    }

    @ParameterizedTest(name = "POST returns 400 when {0}")
    @MethodSource("unreadableProductRequests")
    void shouldRejectUnreadableBody(String scenario, String body) throws Exception {
        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(productService);
    }

    @ParameterizedTest(name = "GET returns 400 when {0}={1}")
    @CsvSource({"page, -1", "size, 0", "size, 101"})
    void shouldRejectOutOfRangePagination(String parameter, String value) throws Exception {
        mockMvc.perform(get(PRODUCTS_URL).param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors[*].field", hasItem(parameter)));

        verifyNoInteractions(productService);
    }

    @ParameterizedTest(name = "GET returns 400 when {0}={1}")
    @CsvSource({"page, abc", "size, ten"})
    void shouldRejectNonNumericPagination(String parameter, String value) throws Exception {
        mockMvc.perform(get(PRODUCTS_URL).param(parameter, value))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @ParameterizedTest(name = "GET /products/{0} returns 400")
    @ValueSource(strings = {"abc", "123", "7c9e6679-7425"})
    void shouldRejectInvalidProductIdInPath(String invalidId) throws Exception {
        mockMvc.perform(get(PRODUCTS_URL + "/" + invalidId))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(productService);
    }

    // ---------- Negative scenarios: business errors mapped by GlobalExceptionHandler ----------

    @Test
    void shouldReturn404WhenProductDoesNotExist() throws Exception {
        when(productService.getProductById(PRODUCT_ID)).thenThrow(new ProductNotFoundException(PRODUCT_ID));

        mockMvc.perform(get(PRODUCT_URL, PRODUCT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.type").value(endsWith("/product-not-found")))
                .andExpect(jsonPath("$.detail").value(containsString(PRODUCT_ID.toString())));
    }

    @Test
    void shouldReturn404WhenUpdatingMissingProduct() throws Exception {
        when(productService.updateProduct(eq(PRODUCT_ID), any(Product.class), eq(FOOD_ID)))
                .thenThrow(new ProductNotFoundException(PRODUCT_ID));

        mockMvc.perform(put(PRODUCT_URL, PRODUCT_ID).contentType(APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn400WhenCategoryDoesNotExist() throws Exception {
        when(productService.createProduct(any(Product.class), eq(FOOD_ID))).thenThrow(new CategoryNotFoundException(FOOD_ID));

        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Category not found"))
                .andExpect(jsonPath("$.type").value(endsWith("/category-not-found")));
    }

    @Test
    void shouldHideInternalDetailsOnUnexpectedError() throws Exception {
        when(productService.getProductById(PRODUCT_ID)).thenThrow(new IllegalStateException("database password is 1234"));

        mockMvc.perform(get(PRODUCT_URL, PRODUCT_ID))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Internal server error"))
                .andExpect(content().string(not(containsString("1234"))));
    }

    @Test
    void shouldReturn500OnUnknownDataIntegrityViolation() throws Exception {
        when(productService.createProduct(any(Product.class), eq(FOOD_ID)))
                .thenThrow(new DataIntegrityViolationException("internal details"));

        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Internal server error"));
    }

    // ---------- Helpers ----------

    private static Product supernovaStarFood() {
        return new Product(PRODUCT_ID, "Supernova Star Food", new BigDecimal("25.50"), FOOD);
    }

    /** price is inserted as raw JSON so that numbers, strings and null can all be tested */
    private static String productRequestJson(String name, String rawPrice, String categoryId) {
        return """
                {"name": %s, "price": %s, "categoryId": %s}
                """.formatted(quoted(name), rawPrice == null ? "null" : rawPrice, quoted(categoryId));
    }

    private static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
