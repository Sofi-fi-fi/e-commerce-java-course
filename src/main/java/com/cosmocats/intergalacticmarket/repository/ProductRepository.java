package com.cosmocats.intergalacticmarket.repository;

import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.model.ProductPage;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository {

    ProductPage findPage(int page, int size);

    Optional<Product> findById(UUID id);

    List<Product> findAllByIds(Collection<UUID> ids);

    Product save(Product product);

    Optional<Product> update(UUID id, Product product);

    void deleteById(UUID id);
}
