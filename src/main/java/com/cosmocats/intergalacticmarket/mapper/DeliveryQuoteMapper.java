package com.cosmocats.intergalacticmarket.mapper;

import com.cosmocats.intergalacticmarket.dto.DeliveryQuoteResponseDto;
import com.cosmocats.intergalacticmarket.model.DeliveryQuote;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DeliveryQuoteMapper {

    DeliveryQuoteResponseDto toDeliveryQuoteDto(DeliveryQuote deliveryQuote);
}
