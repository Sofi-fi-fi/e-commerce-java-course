package com.cosmocats.intergalacticmarket.mapper;

import com.cosmocats.intergalacticmarket.model.Order;
import com.cosmocats.intergalacticmarket.model.OrderItem;
import com.cosmocats.intergalacticmarket.model.PopularProduct;
import com.cosmocats.intergalacticmarket.repository.entity.OrderEntity;
import com.cosmocats.intergalacticmarket.repository.entity.OrderItemEntity;
import com.cosmocats.intergalacticmarket.repository.projection.PopularProductProjection;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderEntityMapper {

    @Mapping(target = "id", source = "reference")
    Order toOrder(OrderEntity orderEntity);

    @Mapping(target = "productId", source = "product.reference")
    OrderItem toOrderItem(OrderItemEntity orderItemEntity);

    PopularProduct toPopularProduct(PopularProductProjection popularProductProjection);
}
