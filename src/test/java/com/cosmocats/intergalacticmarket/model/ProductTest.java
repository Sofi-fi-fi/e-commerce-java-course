package com.cosmocats.intergalacticmarket.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Product price format")
class ProductTest {

    private static final Category FOOD = new Category(UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01"), "Food");
    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void shouldNormalisePriceToTwoDecimalPlaces() {
        Product product = new Product(PRODUCT_ID, "Star Food", new BigDecimal("10"), FOOD);

        assertThat(product.getPrice()).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    void shouldNormaliseChangedPriceToTwoDecimalPlaces() {
        Product product = new Product(PRODUCT_ID, "Star Food", new BigDecimal("10.00"), FOOD);

        product.setPrice(new BigDecimal("12.5"));

        assertThat(product.getPrice()).isEqualTo(new BigDecimal("12.50"));
    }
}
