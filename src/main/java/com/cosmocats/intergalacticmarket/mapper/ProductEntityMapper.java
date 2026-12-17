package com.cosmocats.intergalacticmarket.mapper;

import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR, uses = CategoryEntityMapper.class)
public interface ProductEntityMapper {

    @Mapping(target = "id", source = "reference")
    Product toProduct(ProductEntity productEntity);
}
