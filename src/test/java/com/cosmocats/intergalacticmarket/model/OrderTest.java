package com.cosmocats.intergalacticmarket.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Order and OrderItem")
class OrderTest {

    private static final Category FOOD = new Category(UUID.randomUUID(), "Food");

    private final Product starFood = new Product(UUID.randomUUID(), "Star Food", new BigDecimal("10.50"), FOOD);
    private final Product cometToy = new Product(UUID.randomUUID(), "Comet Toy", new BigDecimal("3.00"), FOOD);

    @Test
    void shouldCopyCartItemsWithPriceAtPurchase() {
        Cart cart = new Cart(UUID.randomUUID());
        cart.addItem(starFood, 2);
        UUID orderId = UUID.randomUUID();

        Order order = Order.fromCart(orderId, cart);
        starFood.setPrice(new BigDecimal("99.99")); // price changes after the purchase

        assertThat(order.getId()).isEqualTo(orderId);
        assertThat(order.getItems()).containsExactly(new OrderItem(starFood.getId(), 2, new BigDecimal("10.50")));
        assertThat(order.getTotal()).isEqualByComparingTo("21.00");
    }

    @Test
    void shouldNotChangeWhenCartChangesAfterOrderIsPlaced() {
        Cart cart = new Cart(UUID.randomUUID());
        cart.addItem(starFood, 1);
        Order order = Order.fromCart(UUID.randomUUID(), cart);

        cart.addItem(cometToy, 5);

        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getTotal()).isEqualByComparingTo("10.50");
    }

    @Test
    void shouldHaveZeroTotalWithoutItems() {
        Order order = new Order(UUID.randomUUID(), List.of());

        assertThat(order.getTotal()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @ParameterizedTest(name = "quantity {0} is rejected")
    @ValueSource(ints = {0, -3})
    void shouldRejectNonPositiveQuantity(int quantity) {
        assertThatThrownBy(() -> new OrderItem(UUID.randomUUID(), quantity, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
