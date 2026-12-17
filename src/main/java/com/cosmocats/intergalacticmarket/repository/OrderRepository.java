package com.cosmocats.intergalacticmarket.repository;

import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderStatus;
import com.cosmocats.intergalacticmarket.model.PopularProduct;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    Optional<Order> findById(UUID id);

    Order save(Order order);

    Optional<Order> updateStatus(UUID id, OrderStatus status);

    void deleteById(UUID id);

    List<PopularProduct> findPopularProducts(OrderStatus excludedStatus, int limit);
}
