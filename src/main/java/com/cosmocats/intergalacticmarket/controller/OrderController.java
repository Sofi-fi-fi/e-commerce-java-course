package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.dto.OrderRequestDto;
import com.cosmocats.intergalacticmarket.dto.OrderResponseDto;
import com.cosmocats.intergalacticmarket.mapper.OrderMapper;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;

    public OrderController(OrderService orderService, OrderMapper orderMapper) {
        this.orderService = orderService;
        this.orderMapper = orderMapper;
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponseDto> getOrderById(@PathVariable UUID id) {
        return ResponseEntity.ok(orderMapper.toOrderDto(orderService.getOrderById(id)));
    }

    @PostMapping
    public ResponseEntity<OrderResponseDto> createOrder(@Valid @RequestBody OrderRequestDto orderRequestDto) {
        Order createdOrder = orderService.createOrder(orderMapper.toOrderLines(orderRequestDto.items()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdOrder.getId())
                .toUri();
        return ResponseEntity.created(location).body(orderMapper.toOrderDto(createdOrder));
    }
}
