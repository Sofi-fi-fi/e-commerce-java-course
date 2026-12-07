package com.cosmocats.intergalacticmarket.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Cart and CartItem")
class CartTest {

    private static final Category FOOD = new Category(UUID.randomUUID(), "Food");

    private final Product starFood = new Product(UUID.randomUUID(), "Star Food", new BigDecimal("10.50"), FOOD);
    private final Product cometToy = new Product(UUID.randomUUID(), "Comet Toy", new BigDecimal("3.00"), FOOD);

    @Test
    void shouldBeEmptyWhenCreated() {
        UUID cartId = UUID.randomUUID();
        Cart cart = new Cart(cartId);

        assertThat(cart.getId()).isEqualTo(cartId);
        assertThat(cart.getItems()).isEmpty();
        assertThat(cart.total()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldIncreaseQuantityWhenSameProductIsAddedAgain() {
        Cart cart = new Cart(UUID.randomUUID());

        cart.addItem(starFood, 1);
        cart.addItem(starFood, 2);

        assertThat(cart.getItems()).hasSize(1);
        assertThat(cart.getItems().getFirst().quantity()).isEqualTo(3);
    }

    @Test
    void shouldCalculateTotalOfAllItems() {
        Cart cart = new Cart(UUID.randomUUID());

        cart.addItem(starFood, 2);  // 21.00
        cart.addItem(cometToy, 3);  //  9.00

        assertThat(cart.total()).isEqualByComparingTo("30.00");
    }

    @Test
    void shouldRemoveItemByProductId() {
        Cart cart = new Cart(UUID.randomUUID());
        cart.addItem(starFood, 1);
        cart.addItem(cometToy, 1);

        cart.removeItem(starFood.getId());

        assertThat(cart.getItems()).extracting(item -> item.product().getId()).containsExactly(cometToy.getId());
    }

    @Test
    void shouldNotExposeInternalItemsForModification() {
        Cart cart = new Cart(UUID.randomUUID());
        cart.addItem(starFood, 1);

        assertThatThrownBy(() -> cart.getItems().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest(name = "quantity {0} is rejected")
    @ValueSource(ints = {0, -1})
    void shouldRejectNonPositiveQuantity(int quantity) {
        assertThatThrownBy(() -> new CartItem(starFood, quantity)).isInstanceOf(IllegalArgumentException.class);
    }
}
