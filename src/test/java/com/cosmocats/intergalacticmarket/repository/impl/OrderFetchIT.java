package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.repository.RepositoryTest;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.CategoryJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderItemJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@RepositoryTest
@DisplayName("Number of SQL queries when an order is loaded")
class OrderFetchIT {

    private static final UUID FOOD_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID STAR_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID COMET_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID GALAXY_FOOD_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID SMALL_ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID BIG_ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d2");
    private static final BigDecimal PRICE = new BigDecimal("10.00");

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

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void resetCatalog() {
        orderItemJpaRepository.deleteAllInBatch();
        orderJpaRepository.deleteAllInBatch();
        productJpaRepository.deleteAllInBatch();
        categoryJpaRepository.deleteAllInBatch();
        CategoryEntity food = categoryJpaRepository.save(new CategoryEntity(FOOD_ID, "Food"));
        productJpaRepository.saveAll(List.of(
                new ProductEntity(STAR_FOOD_ID, "Star Food", PRICE, food),
                new ProductEntity(COMET_FOOD_ID, "Comet Food", PRICE, food),
                new ProductEntity(GALAXY_FOOD_ID, "Galaxy Food", PRICE, food)));
    }

    @Test
    void shouldNotExecuteSeparateQueryForEveryProduct() {
        saveOrder(SMALL_ORDER_ID, STAR_FOOD_ID);
        saveOrder(BIG_ORDER_ID, STAR_FOOD_ID, COMET_FOOD_ID, GALAXY_FOOD_ID);

        long queriesForOneProduct = countQueriesToLoadOrder(SMALL_ORDER_ID);
        long queriesForThreeProducts = countQueriesToLoadOrder(BIG_ORDER_ID);

        assertThat(queriesForOneProduct).isPositive();
        assertThat(queriesForThreeProducts).isEqualTo(queriesForOneProduct);
    }

    private long countQueriesToLoadOrder(UUID orderId) {
        entityManager.flush();
        entityManager.clear();
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        orderRepository.findById(orderId).orElseThrow();

        long queryCount = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return queryCount;
    }

    private void saveOrder(UUID orderId, UUID... productIds) {
        List<OrderItem> items = List.of(productIds).stream()
                .map(productId -> new OrderItem(productId, 1, PRICE))
                .toList();
        orderRepository.save(new Order(orderId, OrderStatus.NEW, Instant.parse("2026-12-01T10:00:00Z"), items));
    }
}
