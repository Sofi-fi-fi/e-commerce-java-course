package com.cosmocats.intergalacticmarket.service.impl;

import com.cosmocats.intergalacticmarket.exception.ProductNotFoundException;
import com.cosmocats.intergalacticmarket.model.Category;
import com.cosmocats.intergalacticmarket.model.Product;
import com.cosmocats.intergalacticmarket.model.ProductPage;
import com.cosmocats.intergalacticmarket.repository.ProductRepository;
import com.cosmocats.intergalacticmarket.service.CategoryService;
import com.cosmocats.intergalacticmarket.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryService categoryService;

    public ProductServiceImpl(ProductRepository productRepository, CategoryService categoryService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductPage getAllProducts(int page, int size) {
        return productRepository.findPage(page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> getProductsByIds(Collection<UUID> ids) {
        return productRepository.findAllByIds(ids);
    }

    @Override
    @Transactional
    public Product createProduct(Product product, UUID categoryId) {
        Category category = categoryService.getCategoryById(categoryId);
        return productRepository.save(withIdAndCategory(product, UUID.randomUUID(), category));
    }

    @Override
    @Transactional
    public Product updateProduct(UUID id, Product product, UUID categoryId) {
        Category category = categoryService.getCategoryById(categoryId);
        return productRepository.update(id, withIdAndCategory(product, id, category))
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    @Transactional
    public void deleteProductById(UUID id) {
        productRepository.deleteById(id);
    }

    private Product withIdAndCategory(Product product, UUID id, Category category) {
        return new Product(id, product.getName(), product.getPrice(), category);
    }
}
