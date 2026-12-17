package com.cosmocats.intergalacticmarket.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Order and OrderItem")
class OrderTest {

    private static final Category FOOD = new Category(UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01"), "Food");
    private static final UUID STAR_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID COMET_TOY_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID CART_ID = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");

    private final Product starFood = new Product(STAR_FOOD_ID, "Star Food", new BigDecimal("10.50"), FOOD);
    private final Product cometToy = new Product(COMET_TOY_ID, "Comet Toy", new BigDecimal("3.00"), FOOD);

    @Test
    void shouldCopyCartItemsWithPriceAtPurchase() {
        Cart cart = new Cart(CART_ID);
        cart.addItem(starFood, 2);

        Order order = Order.fromCart(ORDER_ID, cart, CREATED_AT);
        starFood.setPrice(new BigDecimal("99.99")); // price changes after the purchase

        assertThat(order.getId()).isEqualTo(ORDER_ID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(order.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(order.getItems()).containsExactly(new OrderItem(starFood.getId(), 2, new BigDecimal("10.50")));
        assertThat(order.getTotal()).isEqualByComparingTo("21.00");
    }

    @Test
    void shouldNotChangeWhenCartChangesAfterOrderIsPlaced() {
        Cart cart = new Cart(CART_ID);
        cart.addItem(starFood, 1);
        Order order = Order.fromCart(ORDER_ID, cart, CREATED_AT);

        cart.addItem(cometToy, 5);

        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getTotal()).isEqualByComparingTo("10.50");
    }

    @Test
    void shouldHaveZeroTotalWithoutItems() {
        Order order = new Order(ORDER_ID, OrderStatus.NEW, CREATED_AT, List.of());

        assertThat(order.getTotal()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @ParameterizedTest(name = "quantity {0} is rejected")
    @ValueSource(ints = {0, -3})
    void shouldRejectNonPositiveQuantity(int quantity) {
        assertThatThrownBy(() -> new OrderItem(STAR_FOOD_ID, quantity, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
