package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.exception.OrderedProductNotFoundException;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("JpaOrderRepository unit tests")
class JpaOrderRepositoryTest {

    private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private ProductJpaRepository productJpaRepository;

    @Mock
    private OrderJpaRepository orderJpaRepository;

    @InjectMocks
    private JpaOrderRepository orderRepository;

    @Test
    void shouldNotSaveOrderWhenProductWasDeletedAfterServiceCheck() {
        Order order = new Order(ORDER_ID, OrderStatus.NEW, Instant.parse("2026-12-01T10:00:00Z"),
                List.of(new OrderItem(PRODUCT_ID, 1, new BigDecimal("10.00"))));
        when(productJpaRepository.findAllByReferenceIn(List.of(PRODUCT_ID))).thenReturn(List.of());

        assertThatThrownBy(() -> orderRepository.save(order))
                .isInstanceOf(OrderedProductNotFoundException.class)
                .hasMessageContaining(PRODUCT_ID.toString());
        verifyNoInteractions(orderJpaRepository);
    }
}
