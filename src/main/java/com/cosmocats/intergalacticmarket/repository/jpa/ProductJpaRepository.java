package com.cosmocats.intergalacticmarket.repository.jpa;

import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, Long> {

    @EntityGraph(attributePaths = "category")
    Optional<ProductEntity> findByReference(UUID reference);

    @EntityGraph(attributePaths = "category")
    List<ProductEntity> findAllByReferenceIn(Collection<UUID> references);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<ProductEntity> findAll(Pageable pageable);
}
