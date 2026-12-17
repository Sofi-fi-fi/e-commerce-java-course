package com.cosmocats.intergalacticmarket.repository.jpa;

import com.cosmocats.intergalacticmarket.repository.entity.OrderItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemJpaRepository extends JpaRepository<OrderItemEntity, Long> {
}
