package com.cosmocats.intergalacticmarket.model;

import java.util.UUID;

public record OrderLine(UUID productId, int quantity) {}
