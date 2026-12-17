package com.cosmocats.intergalacticmarket.repository.impl;

import com.cosmocats.intergalacticmarket.mapper.CategoryEntityMapper;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.repository.CategoryRepository;
import com.cosmocats.intergalacticmarket.repository.entity.CategoryEntity;
import com.cosmocats.intergalacticmarket.repository.jpa.CategoryJpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JpaCategoryRepository implements CategoryRepository {

    private final CategoryJpaRepository categoryJpaRepository;
    private final CategoryEntityMapper categoryEntityMapper;

    public JpaCategoryRepository(CategoryJpaRepository categoryJpaRepository, CategoryEntityMapper categoryEntityMapper) {
        this.categoryJpaRepository = categoryJpaRepository;
        this.categoryEntityMapper = categoryEntityMapper;
    }

    @Override
    public List<Category> findAll() {
        return categoryJpaRepository.findAll(Sort.by("name")).stream()
                .map(categoryEntityMapper::toCategory)
                .toList();
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return categoryJpaRepository.findByReference(id)
                .map(categoryEntityMapper::toCategory);
    }

    @Override
    public Category save(Category category) {
        CategoryEntity categoryEntity = new CategoryEntity(category.getId(), category.getName());
        return categoryEntityMapper.toCategory(categoryJpaRepository.save(categoryEntity));
    }

    @Override
    public Optional<Category> update(UUID id, Category category) {
        return categoryJpaRepository.findByReference(id)
                .map(categoryEntity -> {
                    categoryEntity.setName(category.getName());
                    return categoryEntityMapper.toCategory(categoryEntity);
                });
    }

    @Override
    public void deleteById(UUID id) {
        categoryJpaRepository.findByReference(id).ifPresent(categoryJpaRepository::delete);
    }
}
