package com.cosmocats.intergalacticmarket.service;

import com.cosmocats.intergalacticmarket.model.DeliveryQuote;

import java.util.UUID;

public interface DeliveryService {

    DeliveryQuote getDeliveryQuote(UUID productId, String planet);
}
