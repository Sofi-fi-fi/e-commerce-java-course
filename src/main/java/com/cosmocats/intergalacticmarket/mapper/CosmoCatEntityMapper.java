package com.cosmocats.intergalacticmarket.mapper;

import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.repository.entity.CosmoCatEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CosmoCatEntityMapper {

    @Mapping(target = "id", source = "reference")
    CosmoCat toCosmoCat(CosmoCatEntity cosmoCatEntity);
}
