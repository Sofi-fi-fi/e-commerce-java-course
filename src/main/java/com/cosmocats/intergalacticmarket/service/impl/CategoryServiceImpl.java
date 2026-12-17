package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.exception.CategoryNotFoundException;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.repository.CategoryRepository;
import com.cosmocats.intergalacticmarket.service.CategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Category getCategoryById(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
    }

    @Override
    @Transactional
    public Category createCategory(Category category) {
        return categoryRepository.save(new Category(UUID.randomUUID(), category.getName()));
    }

    @Override
    @Transactional
    public Category updateCategory(UUID id, Category category) {
        return categoryRepository.update(id, category)
                .orElseThrow(() -> new CategoryNotFoundException(id));
    }

    @Override
    @Transactional
    public void deleteCategoryById(UUID id) {
        categoryRepository.deleteById(id);
    }
}
