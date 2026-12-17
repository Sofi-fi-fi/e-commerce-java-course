package com.cosmocats.intergalacticmarket.mapper;

import com.cosmocats.intergalacticmarket.dto.PopularProductResponseDto;
import com.cosmocats.intergalacticmarket.model.PopularProduct;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReportMapper {

    PopularProductResponseDto toPopularProductDto(PopularProduct popularProduct);
}
