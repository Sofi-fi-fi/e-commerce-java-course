package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles;
import com.cosmocats.intergalacticmarket.featuretoggle.annotation.FeatureToggle;
import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.service.CosmoCatService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CosmoCatServiceImpl implements CosmoCatService {

    private static final List<CosmoCat> COSMO_CATS = List.of(
            new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c01"), "Nebula", "MARS"),
            new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c02"), "Comet", "JUPITER"),
            new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c03"), "Orion", "SATURN"));

    @Override
    @FeatureToggle(FeatureToggles.COSMO_CATS)
    public List<CosmoCat> getCosmoCats() {
        return COSMO_CATS;
    }
}
