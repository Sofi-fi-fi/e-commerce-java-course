package com.cosmocats.intergalacticmarket.mapper;

import com.cosmocats.intergalacticmarket.dto.OrderItemRequestDto;
import com.cosmocats.intergalacticmarket.dto.OrderItemResponseDto;
import com.cosmocats.intergalacticmarket.dto.OrderResponseDto;
import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.OrderLine;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderMapper {

    List<OrderLine> toOrderLines(List<OrderItemRequestDto> orderItemRequestDtos);

    OrderResponseDto toOrderDto(Order order);

    @Mapping(target = "subtotal", expression = "java(orderItem.subtotal())")
    OrderItemResponseDto toOrderItemDto(OrderItem orderItem);
}
