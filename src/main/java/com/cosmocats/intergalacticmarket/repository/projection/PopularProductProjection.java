package com.cosmocats.intergalacticmarket.repository.projection;

import java.util.UUID;

public interface PopularProductProjection {

    UUID getProductId();

    String getProductName();

    Long getTotalQuantity();
}
