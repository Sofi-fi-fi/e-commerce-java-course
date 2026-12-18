package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.model.CosmoCat;
import com.cosmocats.intergalacticmarket.repository.RepositoryTest;
import com.cosmocats.intergalacticmarket.repository.jpa.CosmoCatJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@RepositoryTest
@DisplayName("JpaCosmoCatRepository with PostgreSQL")
class JpaCosmoCatRepositoryIT {

    private static final UUID COMET_ID = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID NEBULA_ID = UUID.fromString("00000000-0000-0000-0000-0000000000c2");
    private static final UUID ORION_ID = UUID.fromString("00000000-0000-0000-0000-0000000000c3");

    @Autowired
    private JpaCosmoCatRepository cosmoCatRepository;

    @Autowired
    private CosmoCatJpaRepository cosmoCatJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldContainCatsAddedByMigration() {
        assertThat(cosmoCatRepository.findAll())
                .extracting(CosmoCat::name)
                .containsExactlyInAnyOrder("Comet", "Nebula", "Orion");
    }

    @Test
    void shouldReturnCatsSortedByName() {
        cosmoCatJpaRepository.deleteAllInBatch();
        insertCat(ORION_ID, "Orion", "SATURN");
        insertCat(COMET_ID, "Comet", "JUPITER");
        insertCat(NEBULA_ID, "Nebula", "MARS");

        assertThat(cosmoCatRepository.findAll()).containsExactly(
                new CosmoCat(COMET_ID, "Comet", "JUPITER"),
                new CosmoCat(NEBULA_ID, "Nebula", "MARS"),
                new CosmoCat(ORION_ID, "Orion", "SATURN"));
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoCats() {
        cosmoCatJpaRepository.deleteAllInBatch();

        assertThat(cosmoCatRepository.findAll()).isEmpty();
    }

    private void insertCat(UUID reference, String name, String homePlanet) {
        jdbcTemplate.update("""
                insert into cosmo_cat (id, reference, name, home_planet)
                values (nextval('cosmo_cat_seq'), ?, ?, ?)
                """, reference, name, homePlanet);
    }
}
