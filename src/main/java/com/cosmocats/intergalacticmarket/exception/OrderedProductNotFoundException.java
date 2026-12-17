package com.cosmocats.intergalacticmarket.exception;

import java.util.UUID;

public class OrderedProductNotFoundException extends RuntimeException {
    public OrderedProductNotFoundException(UUID productId) {
        super("Ordered product with id " + productId + " not found");
    }
}
