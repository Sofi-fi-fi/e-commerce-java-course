package com.cosmocats.intergalacticmarket.dto;

import java.util.UUID;

public record PopularProductResponseDto(UUID productId, String productName, long totalQuantity) {}
