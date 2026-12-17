package com.cosmocats.intergalacticmarket.service;

import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderLine;
import com.cosmocats.intergalacticmarket.model.OrderStatus;

import java.util.List;
import java.util.UUID;

public interface OrderService {

    Order getOrderById(UUID id);

    Order createOrder(List<OrderLine> orderLines);

    Order changeOrderStatus(UUID id, OrderStatus newStatus);

    void deleteOrderById(UUID id);
}
