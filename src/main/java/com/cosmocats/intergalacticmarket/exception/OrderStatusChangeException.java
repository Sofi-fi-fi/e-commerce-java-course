package com.cosmocats.intergalacticmarket.exception;

import com.cosmocats.intergalacticmarket.model.OrderStatus;

import java.util.UUID;

public class OrderStatusChangeException extends RuntimeException {
    public OrderStatusChangeException(UUID id, OrderStatus currentStatus, OrderStatus newStatus) {
        super("Order with id " + id + " cannot change status from " + currentStatus + " to " + newStatus);
    }
}
