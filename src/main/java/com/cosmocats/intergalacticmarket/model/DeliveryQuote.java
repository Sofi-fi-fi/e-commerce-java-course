package com.cosmocats.intergalacticmarket.model;

import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryQuote(UUID productId, String planet, BigDecimal deliveryCost, int deliveryDays, BigDecimal totalPrice) {}
