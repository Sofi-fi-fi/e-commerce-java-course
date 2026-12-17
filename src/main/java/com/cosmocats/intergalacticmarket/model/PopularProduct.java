package com.cosmocats.intergalacticmarket.model;

import java.util.UUID;

public record PopularProduct(UUID productId, String productName, long totalQuantity) {}
