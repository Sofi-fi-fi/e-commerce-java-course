package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.AbstractPostgresIT;
import com.cosmocats.intergalacticmarket.mapper.OrderEntityMapperImpl;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.model.PopularProduct;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.CategoryJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderItemJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ImportAutoConfiguration(LiquibaseAutoConfiguration.class)
@Import({JpaOrderRepository.class, OrderEntityMapperImpl.class})
@DisplayName("JpaOrderRepository with PostgreSQL")
class JpaOrderRepositoryIT extends AbstractPostgresIT {

    private static final UUID FOOD_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID STAR_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID COMET_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID SECOND_ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d2");
    private static final UUID UNKNOWN_ID = UUID.fromString("00000000-0000-0000-0000-00000000dead");
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    private JpaOrderRepository orderRepository;

    @Autowired
    private OrderJpaRepository orderJpaRepository;

    @Autowired
    private OrderItemJpaRepository orderItemJpaRepository;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private CategoryJpaRepository categoryJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void resetCatalog() {
        orderItemJpaRepository.deleteAllInBatch();
        orderJpaRepository.deleteAllInBatch();
        productJpaRepository.deleteAllInBatch();
        categoryJpaRepository.deleteAllInBatch();
        CategoryEntity food = categoryJpaRepository.save(new CategoryEntity(FOOD_ID, "Food"));
        productJpaRepository.saveAll(List.of(
                new ProductEntity(STAR_FOOD_ID, "Star Food", new BigDecimal("10.50"), food),
                new ProductEntity(COMET_FOOD_ID, "Comet Food", new BigDecimal("3.00"), food)));
        flushAndClear();
    }

    @Test
    void shouldSaveOrderAndFindItByNaturalId() {
        saveOrder();

        Order found = orderRepository.findById(ORDER_ID).orElseThrow();

        assertThat(found.getId()).isEqualTo(ORDER_ID);
        assertThat(found.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(found.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(found.getItems()).containsExactly(
                new OrderItem(STAR_FOOD_ID, 2, new BigDecimal("10.50")),
                new OrderItem(COMET_FOOD_ID, 1, new BigDecimal("3.00")));
        assertThat(found.getTotal()).isEqualByComparingTo("24.00");
    }

    @Test
    void shouldReturnEmptyWhenOrderDoesNotExist() {
        assertThat(orderRepository.findById(UNKNOWN_ID)).isEmpty();
    }

    @Test
    void shouldUpdateStatus() {
        saveOrder();

        orderRepository.updateStatus(ORDER_ID, OrderStatus.PAID);
        flushAndClear();

        assertThat(orderRepository.findById(ORDER_ID)).get().extracting(Order::getStatus).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void shouldReturnEmptyWhenUpdatingStatusOfUnknownOrder() {
        assertThat(orderRepository.updateStatus(UNKNOWN_ID, OrderStatus.PAID)).isEmpty();
    }

    @Test
    void shouldDeleteOrderWithItemsAndKeepProducts() {
        saveOrder();

        orderRepository.deleteById(ORDER_ID);
        flushAndClear();

        assertThat(orderJpaRepository.count()).isZero();
        assertThat(orderItemJpaRepository.count()).isZero();
        assertThat(productJpaRepository.count()).isEqualTo(2);
    }

    @Test
    void shouldIgnoreDeletionOfUnknownOrder() {
        saveOrder();

        orderRepository.deleteById(UNKNOWN_ID);
        flushAndClear();

        assertThat(orderJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldRejectSecondOrderWithSameNaturalId() {
        saveOrder();
        orderRepository.save(new Order(ORDER_ID, OrderStatus.NEW, CREATED_AT, List.of()));

        assertThatThrownBy(() -> orderJpaRepository.flush())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_orders_reference");
    }

    @Test
    void shouldReturnPopularProductsSortedByTotalQuantity() {
        saveOrder(ORDER_ID, OrderStatus.NEW, starFood(2), cometFood(1));
        saveOrder(SECOND_ORDER_ID, OrderStatus.PAID, cometFood(4));

        assertThat(orderRepository.findPopularProducts(OrderStatus.CANCELLED, 10)).containsExactly(
                new PopularProduct(COMET_FOOD_ID, "Comet Food", 5),
                new PopularProduct(STAR_FOOD_ID, "Star Food", 2));
    }

    @Test
    void shouldNotCountOrdersWithExcludedStatusInPopularProducts() {
        saveOrder(ORDER_ID, OrderStatus.NEW, starFood(2));
        saveOrder(SECOND_ORDER_ID, OrderStatus.CANCELLED, starFood(1), cometFood(100));

        assertThat(orderRepository.findPopularProducts(OrderStatus.CANCELLED, 10))
                .containsExactly(new PopularProduct(STAR_FOOD_ID, "Star Food", 2));
    }

    @Test
    void shouldLimitPopularProducts() {
        saveOrder(ORDER_ID, OrderStatus.NEW, starFood(2), cometFood(1));

        assertThat(orderRepository.findPopularProducts(OrderStatus.CANCELLED, 1))
                .containsExactly(new PopularProduct(STAR_FOOD_ID, "Star Food", 2));
    }

    private void saveOrder() {
        saveOrder(ORDER_ID, OrderStatus.NEW, starFood(2), cometFood(1));
    }

    private void saveOrder(UUID id, OrderStatus status, OrderItem... items) {
        orderRepository.save(new Order(id, status, CREATED_AT, List.of(items)));
        flushAndClear();
    }

    private static OrderItem starFood(int quantity) {
        return new OrderItem(STAR_FOOD_ID, quantity, new BigDecimal("10.50"));
    }

    private static OrderItem cometFood(int quantity) {
        return new OrderItem(COMET_FOOD_ID, quantity, new BigDecimal("3.00"));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
