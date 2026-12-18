package com.cosmocats.intergalacticmarket.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "cosmo_cat")
public class CosmoCatEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "cosmo_cat_seq")
    @SequenceGenerator(name = "cosmo_cat_seq", sequenceName = "cosmo_cat_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private UUID reference;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "home_planet", nullable = false, length = 20)
    private String homePlanet;

    protected CosmoCatEntity() {
    }

    public UUID getReference() {
        return reference;
    }

    public String getName() {
        return name;
    }

    public String getHomePlanet() {
        return homePlanet;
    }
}
