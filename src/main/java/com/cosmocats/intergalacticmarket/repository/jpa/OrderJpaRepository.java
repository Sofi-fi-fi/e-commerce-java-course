package com.cosmocats.intergalacticmarket.repository.jpa;

import com.cosmocats.intergalacticmarket.repository.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, Long> {
}
