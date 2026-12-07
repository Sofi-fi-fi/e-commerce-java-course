package com.cosmocats.intergalacticmarket.client;

import com.cosmocats.intergalacticmarket.model.DeliveryTariff;

public interface DeliveryClient {

    DeliveryTariff getTariffByPlanet(String planet);
}
