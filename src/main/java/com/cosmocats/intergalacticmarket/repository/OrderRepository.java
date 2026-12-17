package com.cosmocats.intergalacticmarket.repository;

import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderStatus;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    Optional<Order> findById(UUID id);

    Order save(Order order);

    Optional<Order> updateStatus(UUID id, OrderStatus status);

    void deleteById(UUID id);
}
