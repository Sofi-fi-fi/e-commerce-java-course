package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.dto.DeliveryQuoteResponseDto;
import com.cosmocats.intergalacticmarket.mapper.DeliveryQuoteMapper;
import com.cosmocats.intergalacticmarket.service.DeliveryService;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products/{id}/delivery")
public class DeliveryController {

    private final DeliveryService deliveryService;
    private final DeliveryQuoteMapper deliveryQuoteMapper;

    public DeliveryController(DeliveryService deliveryService, DeliveryQuoteMapper deliveryQuoteMapper) {
        this.deliveryService = deliveryService;
        this.deliveryQuoteMapper = deliveryQuoteMapper;
    }

    @GetMapping
    public ResponseEntity<DeliveryQuoteResponseDto> getDeliveryQuote(
            @PathVariable UUID id,
            @RequestParam @Pattern(regexp = "[A-Z]{3,20}") String planet) {
        return ResponseEntity.ok(deliveryQuoteMapper.toDeliveryQuoteDto(deliveryService.getDeliveryQuote(id, planet)));
    }
}
