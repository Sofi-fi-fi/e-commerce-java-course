package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.exception.CategoryNotFoundException;
import com.cosmocats.intergalacticmarket.mapper.ProductEntityMapper;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.model.ProductPage;
import com.cosmocats.intergalacticmarket.repository.ProductRepository;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
import com.cosmocats.intergalacticmarket.repository.entity.ProductEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.CategoryJpaRepository;
import com.cosmocats.intergalacticmarket.repository.jpa.ProductJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JpaProductRepository implements ProductRepository {

    private final ProductJpaRepository productJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;
    private final ProductEntityMapper productEntityMapper;

    public JpaProductRepository(ProductJpaRepository productJpaRepository,
                                CategoryJpaRepository categoryJpaRepository,
                                ProductEntityMapper productEntityMapper) {
        this.productJpaRepository = productJpaRepository;
        this.categoryJpaRepository = categoryJpaRepository;
        this.productEntityMapper = productEntityMapper;
    }

    @Override
    public ProductPage findPage(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("reference"));
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            return new ProductPage(List.of(), productJpaRepository.count());
        }
        Page<Product> products = productJpaRepository.findAll(pageable).map(productEntityMapper::toProduct);
        return new ProductPage(products.getContent(), products.getTotalElements());
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return productJpaRepository.findByReference(id)
                .map(productEntityMapper::toProduct);
    }

    @Override
    public List<Product> findAllByIds(Collection<UUID> ids) {
        return productJpaRepository.findAllByReferenceIn(ids).stream()
                .map(productEntityMapper::toProduct)
                .toList();
    }

    @Override
    public Product save(Product product) {
        ProductEntity productEntity = new ProductEntity(
                product.getId(), product.getName(), product.getPrice(), findCategoryEntity(product.getCategory()));
        return productEntityMapper.toProduct(productJpaRepository.save(productEntity));
    }

    @Override
    public Optional<Product> update(UUID id, Product product) {
        return productJpaRepository.findByReference(id)
                .map(productEntity -> {
                    productEntity.setName(product.getName());
                    productEntity.setPrice(product.getPrice());
                    productEntity.setCategory(findCategoryEntity(product.getCategory()));
                    return productEntityMapper.toProduct(productEntity);
                });
    }

    @Override
    public void deleteById(UUID id) {
        productJpaRepository.findByReference(id).ifPresent(productJpaRepository::delete);
    }

    private CategoryEntity findCategoryEntity(Category category) {
        return categoryJpaRepository.findByReference(category.getId())
                .orElseThrow(() -> new CategoryNotFoundException(category.getId()));
    }
}
