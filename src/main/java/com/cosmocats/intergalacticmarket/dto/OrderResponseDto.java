package com.cosmocats.intergalacticmarket.dto;

import com.cosmocats.intergalacticmarket.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponseDto(UUID id, OrderStatus status, Instant createdAt, List<OrderItemResponseDto> items, BigDecimal total) {}
