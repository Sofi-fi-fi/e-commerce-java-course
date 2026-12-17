package com.cosmocats.intergalacticmarket.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OrderStatus transitions")
class OrderStatusTest {

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @CsvSource({"NEW, PAID", "NEW, CANCELLED", "PAID, SHIPPED", "PAID, CANCELLED"})
    void shouldAllowTransition(OrderStatus currentStatus, OrderStatus newStatus) {
        assertThat(currentStatus.canChangeTo(newStatus)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} is rejected")
    @CsvSource({"NEW, NEW", "NEW, SHIPPED", "PAID, NEW", "SHIPPED, CANCELLED", "CANCELLED, PAID"})
    void shouldRejectTransition(OrderStatus currentStatus, OrderStatus newStatus) {
        assertThat(currentStatus.canChangeTo(newStatus)).isFalse();
    }
}
