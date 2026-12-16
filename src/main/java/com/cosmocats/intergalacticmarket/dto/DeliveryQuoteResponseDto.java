package com.cosmocats.intergalacticmarket.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryQuoteResponseDto(UUID productId, String planet, BigDecimal deliveryCost, int deliveryDays, BigDecimal totalPrice) {}
