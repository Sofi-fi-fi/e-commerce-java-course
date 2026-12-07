package com.cosmocats.intergalacticmarket.client;

import java.math.BigDecimal;

public record DeliveryTariffResponse(String planet, BigDecimal cost, Integer days) {}
