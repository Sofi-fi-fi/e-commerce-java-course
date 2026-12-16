package com.cosmocats.intergalacticmarket.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record DeliveryTariff(String planet, BigDecimal cost, int days) {

    public DeliveryTariff {
        cost = cost.setScale(2, RoundingMode.HALF_UP);
    }
}
