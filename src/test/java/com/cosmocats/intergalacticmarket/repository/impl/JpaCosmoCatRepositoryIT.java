package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.repository.RepositoryTest;
import com.cosmocats.intergalacticmarket.repository.jpa.CosmoCatJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@RepositoryTest
@DisplayName("JpaCosmoCatRepository with PostgreSQL")
class JpaCosmoCatRepositoryIT {

    @Autowired
    private JpaCosmoCatRepository cosmoCatRepository;

    @Autowired
    private CosmoCatJpaRepository cosmoCatJpaRepository;

    @Test
    void shouldReturnCatsFromMigrationSortedByName() {
        assertThat(cosmoCatRepository.findAll()).containsExactly(
                new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c02"), "Comet", "JUPITER"),
                new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c01"), "Nebula", "MARS"),
                new CosmoCat(UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c03"), "Orion", "SATURN"));
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoCats() {
        cosmoCatJpaRepository.deleteAllInBatch();

        assertThat(cosmoCatRepository.findAll()).isEmpty();
    }
}
