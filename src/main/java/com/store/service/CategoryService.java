package com.store.service;

import com.store.exception.CategoryInUseException;
import com.store.exception.CategoryNotFoundException;
import com.store.exception.DuplicateCategoryNameException;
import com.store.model.Category;
import com.store.model.Product;
import com.store.repository.CategoryRepository;
import com.store.repository.ProductRepository;
import com.store.web.dto.CategoryDto;
import com.store.web.dto.CreateCategoryRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryService.class);

    private final CategoryRepository repository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository repository, ProductRepository productRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
    }

    public List<CategoryDto> findAll() {
        List<CategoryDto> result = new ArrayList<>();
        for (Category category : repository.findAll()) {
            result.add(toDto(category));
        }
        return result;
    }

    public CategoryDto findById(Long id) {
        return toDto(getCategory(id));
    }

    public CategoryDto create(CreateCategoryRequest request) {
        if (repository.existsByNameIgnoreCase(request.name())) {
            log.warn("refused to create category with duplicate name {}", request.name());
            throw new DuplicateCategoryNameException(request.name());
        }
        Category created = repository.save(new Category(request.name()));
        log.info("created category {}", created.getId());
        return toDto(created);
    }

    public CategoryDto update(Long id, CreateCategoryRequest request) {
        Category category = getCategory(id);
        if (!category.getName().equalsIgnoreCase(request.name())
                && repository.existsByNameIgnoreCase(request.name())) {
            log.warn("refused to rename category {} to duplicate name {}", id, request.name());
            throw new DuplicateCategoryNameException(request.name());
        }
        category.setName(request.name());
        Category updated = repository.save(category);
        log.info("updated category {}", id);
        return toDto(updated);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            log.warn("refused to delete missing category {}", id);
            throw new CategoryNotFoundException(id);
        }
        if (productRepository.existsByCategoryId(id)) {
            long productCount = productRepository.countByCategoryId(id);
            log.warn("refused to delete category {} which still has {} products", id, productCount);
            throw new CategoryInUseException(id, productCount);
        }
        repository.deleteById(id);
        log.info("deleted category {}", id);
    }

    private Category getCategory(Long id) {
        Optional<Category> category = repository.findById(id);
        if (category.isEmpty()) {
            log.warn("category {} not found", id);
            throw new CategoryNotFoundException(id);
        }
        return category.get();
    }

    private CategoryDto toDto(Category category) {
        int productCount = 0;
        long stockValue = 0;
        for (Product product : productRepository.findByCategoryId(category.getId())) {
            productCount++;
            stockValue += (long) product.getPrice() * product.getStock();
        }
        return new CategoryDto(category.getId(), category.getName(), productCount, stockValue);
    }
}
