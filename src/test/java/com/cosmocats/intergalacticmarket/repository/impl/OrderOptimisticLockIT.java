package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.repository.RepositoryTest;
import com.cosmocats.intergalacticmarket.repository.jpa.OrderJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RepositoryTest
@DisplayName("Optimistic locking of orders")
class OrderOptimisticLockIT {

    private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000d1");

    @Autowired
    private JpaOrderRepository orderRepository;

    @Autowired
    private OrderJpaRepository orderJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldRejectStatusChangeWhenOrderWasChangedByAnotherTransaction() {
        orderRepository.save(new Order(ORDER_ID, OrderStatus.PAID, Instant.parse("2026-12-01T10:00:00Z"), List.of()));
        entityManager.flush();
        entityManager.clear();

        orderRepository.findById(ORDER_ID).orElseThrow();
        jdbcTemplate.update("update orders set status = 'CANCELLED', version = version + 1 where reference = ?", ORDER_ID);
        orderRepository.updateStatus(ORDER_ID, OrderStatus.SHIPPED);

        assertThatThrownBy(() -> orderJpaRepository.flush())
                .isInstanceOf(OptimisticLockingFailureException.class);
    }
}
