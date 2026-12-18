package com.cosmocats.intergalacticmarket.repository.jpa;

import com.cosmocats.intergalacticmarket.repository.entity.CosmoCatEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CosmoCatJpaRepository extends JpaRepository<CosmoCatEntity, Long> {
}
