package com.cosmocats.intergalacticmarket.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponseDto(UUID productId, int quantity, BigDecimal priceAtPurchase, BigDecimal subtotal) {}
