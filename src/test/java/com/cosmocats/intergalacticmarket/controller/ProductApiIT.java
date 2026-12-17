package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.PostgresTestConfiguration;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.repository.CategoryRepository;
import com.cosmocats.intergalacticmarket.repository.ProductRepository;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.CategoryJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@DisplayName("Product API: controller -> service -> repository -> PostgreSQL")
class ProductApiIT {

    private static final String PRODUCTS_URL = "/api/v1/products";
    private static final String PRODUCT_URL = PRODUCTS_URL + "/{id}";

    private static final UUID FOOD_ID = UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01");
    private static final UUID TOYS_ID = UUID.fromString("a1d4e6f8-2b3c-4d5e-8f90-1a2b3c4d5e02");
    private static final UUID FURNITURE_ID = UUID.fromString("c7e9f1a3-4b5d-4e6f-9a0b-2c3d4e5f6a03");

    private static final UUID FIRST_PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND_PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD_PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-00000000dead");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private CategoryJpaRepository categoryJpaRepository;

    @BeforeEach
    void resetCatalog() {
        productJpaRepository.deleteAllInBatch();
        categoryJpaRepository.deleteAllInBatch();
        categoryJpaRepository.saveAll(List.of(
                new CategoryEntity(FOOD_ID, "Food"),
                new CategoryEntity(TOYS_ID, "Toys"),
                new CategoryEntity(FURNITURE_ID, "Furniture")));
    }

    // ---------- create ----------

    @Test
    void shouldCreateProduct() throws Exception {
        MvcResult created = mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON)
                        .content(productJson("Nebula Night Food", "12.30", FOOD_ID)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Nebula Night Food"))
                .andExpect(jsonPath("$.categoryName").value("Food"))
                .andReturn();

        UUID id = UUID.fromString(JsonPath.read(created.getResponse().getContentAsString(), "$.id"));
        assertThat(created.getResponse().getHeader("Location")).endsWith(PRODUCTS_URL + "/" + id);
        assertThat(productJpaRepository.findAll()).extracting(ProductEntity::getReference).containsExactly(id);
    }

    @Test
    void shouldNotCreateProductWithUnknownCategory() throws Exception {
        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON)
                        .content(productJson("Star Food", "10.00", UNKNOWN_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Category not found"));

        assertThat(productJpaRepository.count()).isZero();
    }

    @Test
    void shouldReturn409WhenProductNameAlreadyExistsInCategory() throws Exception {
        saveProduct(FIRST_PRODUCT_ID, "Cosmic Star Treats", "15.99", FOOD_ID);

        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON)
                        .content(productJson("Cosmic Star Treats", "20.00", FOOD_ID)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Product with this name already exists in the category"));

        assertThat(productJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldReturnSamePriceFormatWhenProductIsCreatedAndRead() throws Exception {
        MvcResult created = mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON)
                        .content(productJson("Star Food", "10", FOOD_ID)))
                .andExpect(status().isCreated())
                .andReturn();
        String createdBody = created.getResponse().getContentAsString();

        MvcResult read = mockMvc.perform(get(PRODUCT_URL, JsonPath.<String>read(createdBody, "$.id")))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(createdBody).contains("\"price\":10.00");
        assertThat(read.getResponse().getContentAsString()).isEqualTo(createdBody);
    }

    // ---------- read ----------

    @Test
    void shouldReturnProductById() throws Exception {
        saveProduct(FIRST_PRODUCT_ID, "Cosmic Star Treats", "15.99", FOOD_ID);

        mockMvc.perform(get(PRODUCT_URL, FIRST_PRODUCT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(FIRST_PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.name").value("Cosmic Star Treats"))
                .andExpect(jsonPath("$.price").value(15.99))
                .andExpect(jsonPath("$.categoryId").value(FOOD_ID.toString()));
    }

    @Test
    void shouldReturn404WhenProductDoesNotExist() throws Exception {
        mockMvc.perform(get(PRODUCT_URL, UNKNOWN_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnPagesSortedById() throws Exception {
        saveProduct(THIRD_PRODUCT_ID, "Comet Scratching Post", "49.99", FOOD_ID);
        saveProduct(FIRST_PRODUCT_ID, "Cosmic Star Treats", "15.99", FOOD_ID);
        saveProduct(SECOND_PRODUCT_ID, "Galaxy Laser Toy", "29.99", TOYS_ID);

        mockMvc.perform(get(PRODUCTS_URL).param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(FIRST_PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.content[1].id").value(SECOND_PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.hasNext").value(true));

        mockMvc.perform(get(PRODUCTS_URL).param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(THIRD_PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void shouldReturnEmptyPageWhenCatalogIsEmpty() throws Exception {
        mockMvc.perform(get(PRODUCTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void shouldReturnAllCategories() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Food", "Toys", "Furniture")));
    }

    // ---------- update ----------

    @Test
    void shouldUpdateProduct() throws Exception {
        saveProduct(FIRST_PRODUCT_ID, "Nebula Night Food", "12.30", FOOD_ID);

        mockMvc.perform(put(PRODUCT_URL, FIRST_PRODUCT_ID).contentType(APPLICATION_JSON)
                        .content(productJson("Comet Night Toy", "15.00", TOYS_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(FIRST_PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.name").value("Comet Night Toy"))
                .andExpect(jsonPath("$.categoryName").value("Toys"));

        Product stored = productRepository.findById(FIRST_PRODUCT_ID).orElseThrow();
        assertThat(stored.getName()).isEqualTo("Comet Night Toy");
        assertThat(stored.getPrice()).isEqualByComparingTo("15.00");
        assertThat(stored.getCategory().getId()).isEqualTo(TOYS_ID);
    }

    @Test
    void shouldReturn404WhenUpdatingUnknownProduct() throws Exception {
        mockMvc.perform(put(PRODUCT_URL, UNKNOWN_ID).contentType(APPLICATION_JSON)
                        .content(productJson("Star Food", "10.00", FOOD_ID)))
                .andExpect(status().isNotFound());

        assertThat(productJpaRepository.count()).isZero();
    }

    // ---------- delete ----------

    @Test
    void shouldDeleteProduct() throws Exception {
        saveProduct(FIRST_PRODUCT_ID, "Cosmic Star Treats", "15.99", FOOD_ID);

        mockMvc.perform(delete(PRODUCT_URL, FIRST_PRODUCT_ID))
                .andExpect(status().isNoContent());

        assertThat(productRepository.findById(FIRST_PRODUCT_ID)).isEmpty();
    }

    @Test
    void shouldReturn204WhenDeletingProductThatDoesNotExist() throws Exception {
        mockMvc.perform(delete(PRODUCT_URL, UNKNOWN_ID))
                .andExpect(status().isNoContent());
    }

    // ---------- helpers ----------

    private void saveProduct(UUID id, String name, String price, UUID categoryId) {
        Category category = categoryRepository.findById(categoryId).orElseThrow();
        productRepository.save(new Product(id, name, new BigDecimal(price), category));
    }

    private static String productJson(String name, String price, UUID categoryId) {
        return """
                {"name": "%s", "price": %s, "categoryId": "%s"}
                """.formatted(name, price, categoryId);
    }
}
