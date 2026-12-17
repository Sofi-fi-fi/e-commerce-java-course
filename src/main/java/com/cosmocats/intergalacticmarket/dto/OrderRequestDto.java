package com.cosmocats.intergalacticmarket.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrderRequestDto(

        @NotEmpty
        @Size(max = 100)
        List<@NotNull @Valid OrderItemRequestDto> items
) {}
