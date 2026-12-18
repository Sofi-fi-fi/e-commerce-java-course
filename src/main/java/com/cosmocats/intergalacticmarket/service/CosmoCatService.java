package com.cosmocats.intergalacticmarket.service;

import com.cosmocats.intergalacticmarket.featuretoggle.FeatureToggles;
import com.cosmocats.intergalacticmarket.featuretoggle.annotation.FeatureToggle;
import com.cosmocats.intergalacticmarket.model.CosmoCat;

import java.util.List;

public interface CosmoCatService {

    @FeatureToggle(FeatureToggles.COSMO_CATS)
    List<CosmoCat> getCosmoCats();
}
