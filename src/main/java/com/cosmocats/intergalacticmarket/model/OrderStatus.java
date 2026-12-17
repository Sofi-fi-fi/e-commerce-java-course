package com.cosmocats.intergalacticmarket.model;

public enum OrderStatus {
    NEW,
    PAID,
    SHIPPED,
    CANCELLED;

    public boolean canChangeTo(OrderStatus newStatus) {
        return switch (this) {
            case NEW -> newStatus == PAID || newStatus == CANCELLED;
            case PAID -> newStatus == SHIPPED || newStatus == CANCELLED;
            case SHIPPED, CANCELLED -> false;
        };
    }
}
