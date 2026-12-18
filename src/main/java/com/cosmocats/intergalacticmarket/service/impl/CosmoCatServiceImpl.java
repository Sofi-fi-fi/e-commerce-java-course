package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.repository.CosmoCatRepository;
import com.cosmocats.intergalacticmarket.service.CosmoCatService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CosmoCatServiceImpl implements CosmoCatService {

    private final CosmoCatRepository cosmoCatRepository;

    public CosmoCatServiceImpl(CosmoCatRepository cosmoCatRepository) {
        this.cosmoCatRepository = cosmoCatRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CosmoCat> getCosmoCats() {
        return cosmoCatRepository.findAll();
    }
}
