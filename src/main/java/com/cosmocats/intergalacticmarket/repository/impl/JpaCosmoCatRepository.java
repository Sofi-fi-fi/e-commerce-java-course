package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.mapper.CosmoCatEntityMapper;
import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.repository.CosmoCatRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.CosmoCatJpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JpaCosmoCatRepository implements CosmoCatRepository {

    private final CosmoCatJpaRepository cosmoCatJpaRepository;
    private final CosmoCatEntityMapper cosmoCatEntityMapper;

    public JpaCosmoCatRepository(CosmoCatJpaRepository cosmoCatJpaRepository, CosmoCatEntityMapper cosmoCatEntityMapper) {
        this.cosmoCatJpaRepository = cosmoCatJpaRepository;
        this.cosmoCatEntityMapper = cosmoCatEntityMapper;
    }

    @Override
    public List<CosmoCat> findAll() {
        return cosmoCatJpaRepository.findAll(Sort.by("name")).stream()
                .map(cosmoCatEntityMapper::toCosmoCat)
                .toList();
    }
}
