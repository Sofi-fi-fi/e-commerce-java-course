package com.cosmocats.intergalacticmarket.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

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
@DisplayName("Product API: controller -> service -> in-memory repository")
class ProductApiIT {

    private static final String PRODUCTS_URL = "/api/v1/products";
    private static final String FOOD_ID = "3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01";
    private static final String TOYS_ID = "a1d4e6f8-2b3c-4d5e-8f90-1a2b3c4d5e02";
    private static final String SEEDED_PRODUCT_ID = "7c9e6679-7425-40de-944b-e07fc1f90ae7";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldCreateReadUpdateAndDeleteProduct() throws Exception {
        MvcResult created = mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON)
                        .content(productJson("Nebula Night Food", "12.30", FOOD_ID)))
                .andExpect(status().isCreated())
                .andReturn();
        String id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get(PRODUCTS_URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nebula Night Food"))
                .andExpect(jsonPath("$.categoryName").value("Food"));

        mockMvc.perform(put(PRODUCTS_URL + "/" + id).contentType(APPLICATION_JSON)
                        .content(productJson("Comet Night Toy", "15.00", TOYS_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Comet Night Toy"))
                .andExpect(jsonPath("$.categoryName").value("Toys"));

        mockMvc.perform(delete(PRODUCTS_URL + "/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get(PRODUCTS_URL + "/" + id)).andExpect(status().isNotFound());
        mockMvc.perform(delete(PRODUCTS_URL + "/" + id)).andExpect(status().isNoContent()); // idempotent
    }

    @Test
    void shouldReturnSeededCategories() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Food", "Toys", "Furniture")));
    }

    @Test
    void shouldReturnSeededProduct() throws Exception {
        mockMvc.perform(get(PRODUCTS_URL + "/" + SEEDED_PRODUCT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cosmic Star Treats"))
                .andExpect(jsonPath("$.categoryId").value(FOOD_ID));
    }

    @Test
    void shouldPaginateProducts() throws Exception {
        mockMvc.perform(get(PRODUCTS_URL).param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void shouldRejectProductWithUnknownCategory() throws Exception {
        mockMvc.perform(post(PRODUCTS_URL).contentType(APPLICATION_JSON)
                        .content(productJson("Star Food", "10.00", UUID.randomUUID().toString())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Category not found"));
    }

    @Test
    void shouldReturn404WhenUpdatingUnknownProduct() throws Exception {
        mockMvc.perform(put(PRODUCTS_URL + "/" + UUID.randomUUID()).contentType(APPLICATION_JSON)
                        .content(productJson("Star Food", "10.00", FOOD_ID)))
                .andExpect(status().isNotFound());
    }

    private static String productJson(String name, String price, String categoryId) {
        return """
                {"name": "%s", "price": %s, "categoryId": "%s"}
                """.formatted(name, price, categoryId);
    }
}
