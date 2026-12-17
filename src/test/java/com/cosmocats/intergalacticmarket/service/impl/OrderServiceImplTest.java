package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.exception.OrderNotFoundException;
import com.cosmocats.intergalacticmarket.exception.OrderStatusChangeException;
import com.cosmocats.intergalacticmarket.exception.OrderedProductNotFoundException;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.OrderLine;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.repository.OrderRepository;
import com.cosmocats.intergalacticmarket.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderServiceImpl unit tests")
class OrderServiceImplTest {

    private static final Category FOOD = new Category(UUID.fromString("3f8c1a52-6b1e-4c7a-9d2e-5a4b7c8d9e01"), "Food");
    private static final UUID STAR_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID COMET_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final Product STAR_FOOD = new Product(STAR_FOOD_ID, "Star Food", new BigDecimal("10.50"), FOOD);
    private static final Product COMET_FOOD = new Product(COMET_FOOD_ID, "Comet Food", new BigDecimal("3.00"), FOOD);

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductService productService;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    void shouldCreateOrderWithCurrentProductPrices() {
        when(productService.getProductsByIds(List.of(STAR_FOOD_ID, COMET_FOOD_ID))).thenReturn(List.of(COMET_FOOD, STAR_FOOD));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.createOrder(List.of(new OrderLine(STAR_FOOD_ID, 2), new OrderLine(COMET_FOOD_ID, 1)));

        assertThat(order.getId()).isNotNull();
        assertThat(order.getCreatedAt()).isNotNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(order.getItems()).containsExactly(
                new OrderItem(STAR_FOOD_ID, 2, new BigDecimal("10.50")),
                new OrderItem(COMET_FOOD_ID, 1, new BigDecimal("3.00")));
        assertThat(order.getTotal()).isEqualByComparingTo("24.00");
    }

    @Test
    void shouldMergeLinesWithSameProduct() {
        when(productService.getProductsByIds(List.of(STAR_FOOD_ID, STAR_FOOD_ID))).thenReturn(List.of(STAR_FOOD));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.createOrder(List.of(new OrderLine(STAR_FOOD_ID, 2), new OrderLine(STAR_FOOD_ID, 3)));

        assertThat(order.getItems()).containsExactly(new OrderItem(STAR_FOOD_ID, 5, new BigDecimal("10.50")));
    }

    @Test
    void shouldNotCreateOrderWhenProductDoesNotExist() {
        when(productService.getProductsByIds(List.of(STAR_FOOD_ID, COMET_FOOD_ID))).thenReturn(List.of(STAR_FOOD));

        assertThatThrownBy(() -> orderService.createOrder(
                List.of(new OrderLine(STAR_FOOD_ID, 1), new OrderLine(COMET_FOOD_ID, 1))))
                .isInstanceOf(OrderedProductNotFoundException.class)
                .hasMessageContaining(COMET_FOOD_ID.toString());
        verifyNoInteractions(orderRepository);
    }

    @Test
    void shouldReturnOrderWhenItExists() {
        Order order = order(OrderStatus.NEW);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));

        assertThat(orderService.getOrderById(ORDER_ID)).isSameAs(order);
    }

    @Test
    void shouldThrowOrderNotFoundWhenOrderDoesNotExist() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderById(ORDER_ID))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessageContaining(ORDER_ID.toString());
    }

    @Test
    void shouldChangeOrderStatus() {
        Order paidOrder = order(OrderStatus.PAID);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order(OrderStatus.NEW)));
        when(orderRepository.updateStatus(ORDER_ID, OrderStatus.PAID)).thenReturn(Optional.of(paidOrder));

        assertThat(orderService.changeOrderStatus(ORDER_ID, OrderStatus.PAID)).isSameAs(paidOrder);
    }

    @Test
    void shouldRejectForbiddenStatusChange() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order(OrderStatus.SHIPPED)));

        assertThatThrownBy(() -> orderService.changeOrderStatus(ORDER_ID, OrderStatus.CANCELLED))
                .isInstanceOf(OrderStatusChangeException.class)
                .hasMessageContaining("from SHIPPED to CANCELLED");
        verify(orderRepository, never()).updateStatus(any(), any());
    }

    @Test
    void shouldThrowOrderNotFoundWhenChangingStatusOfMissingOrder() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.changeOrderStatus(ORDER_ID, OrderStatus.PAID))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void shouldDelegateDeletionToRepository() {
        orderService.deleteOrderById(ORDER_ID);

        verify(orderRepository).deleteById(ORDER_ID);
    }

    private static Order order(OrderStatus status) {
        return new Order(ORDER_ID, status, Instant.parse("2026-12-01T10:00:00Z"),
                List.of(new OrderItem(STAR_FOOD_ID, 1, new BigDecimal("10.50"))));
    }
}
