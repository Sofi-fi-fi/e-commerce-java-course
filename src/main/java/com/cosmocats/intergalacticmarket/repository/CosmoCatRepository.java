package com.cosmocats.intergalacticmarket.repository;

import com.cosmocats.intergalacticmarket.model.CosmoCat;

import java.util.List;

public interface CosmoCatRepository {

    List<CosmoCat> findAll();
}
