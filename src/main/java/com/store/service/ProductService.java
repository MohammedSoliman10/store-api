package com.store.service;

import com.store.exception.CategoryNotFoundException;
import com.store.exception.DuplicateProductNameException;
import com.store.exception.InsufficientStockException;
import com.store.exception.PriceChangeTooLargeException;
import com.store.exception.ProductNotFoundException;
import com.store.exception.SupplierNotFoundException;
import com.store.model.Category;
import com.store.model.Product;
import com.store.model.Supplier;
import com.store.repository.CategoryRepository;
import com.store.repository.ProductRepository;
import com.store.repository.SupplierRepository;
import com.store.web.dto.CreateProductRequest;
import com.store.web.dto.ProductDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository repository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;

    public ProductService(ProductRepository repository,
                          CategoryRepository categoryRepository,
                          SupplierRepository supplierRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.supplierRepository = supplierRepository;
    }

    public List<ProductDto> findAll() {
        return toDtos(repository.findAll());
    }

    public List<ProductDto> findProductsByCategory(Long categoryId) {
        if (!categoryRepository.existsById(categoryId)) {
            log.warn("category {} not found", categoryId);
            throw new CategoryNotFoundException(categoryId);
        }
        return toDtos(repository.findByCategoryId(categoryId));
    }

    public List<ProductDto> findProductsBySupplier(Long supplierId) {
        if (!supplierRepository.existsById(supplierId)) {
            log.warn("supplier {} not found", supplierId);
            throw new SupplierNotFoundException(supplierId);
        }
        return toDtos(repository.findBySupplierId(supplierId));
    }

    public ProductDto findById(Long id) {
        return toDto(getProduct(id));
    }

    public ProductDto create(CreateProductRequest request) {
        if (repository.existsByNameIgnoreCase(request.name())) {
            log.warn("refused to create product with duplicate name {}", request.name());
            throw new DuplicateProductNameException(request.name());
        }
        Category category = getCategory(request.categoryId());
        Supplier supplier = getSupplier(request.supplierId());
        Product created = repository.save(
                new Product(request.name(), request.price(), request.stock(), category, supplier));
        log.info("created product {}", created.getId());
        return toDto(created);
    }

    public ProductDto update(Long id, CreateProductRequest request) {
        Product product = getProduct(id);
        if (!product.getName().equalsIgnoreCase(request.name())
                && repository.existsByNameIgnoreCase(request.name())) {
            log.warn("refused to rename product {} to duplicate name {}", id, request.name());
            throw new DuplicateProductNameException(request.name());
        }
        long currentPrice = product.getPrice();
        long requestedPrice = request.price();
        if (Math.abs(requestedPrice - currentPrice) * 2 > currentPrice) {
            log.warn("refused to change price of product {} from {} to {}",
                    id, currentPrice, requestedPrice);
            throw new PriceChangeTooLargeException(currentPrice, requestedPrice);
        }
        product.setName(request.name());
        product.setPrice(request.price());
        product.setStock(request.stock());
        product.setCategory(getCategory(request.categoryId()));
        product.setSupplier(getSupplier(request.supplierId()));
        Product updated = repository.save(product);
        log.info("updated product {}", id);
        return toDto(updated);
    }

    public ProductDto sell(Long id, Integer quantity) {
        Product product = getProduct(id);
        if (quantity > product.getStock()) {
            log.warn("refused to sell {} units of product {}, only {} in stock",
                    quantity, id, product.getStock());
            throw new InsufficientStockException(id, product.getStock(), quantity);
        }
        product.setStock(product.getStock() - quantity);
        Product sold = repository.save(product);
        log.info("sold {} units of product {}, stock is now {}", quantity, id, sold.getStock());
        return toDto(sold);
    }

    public ProductDto restock(Long id, Integer quantity) {
        Product product = getProduct(id);
        product.setStock(product.getStock() + quantity);
        Product restocked = repository.save(product);
        log.info("restocked {} units of product {}, stock is now {}", quantity, id, restocked.getStock());
        return toDto(restocked);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            log.warn("refused to delete missing product {}", id);
            throw new ProductNotFoundException(id);
        }
        repository.deleteById(id);
        log.info("deleted product {}", id);
    }

    private Product getProduct(Long id) {
        Optional<Product> product = repository.findById(id);
        if (product.isEmpty()) {
            log.warn("product {} not found", id);
            throw new ProductNotFoundException(id);
        }
        return product.get();
    }

    private Category getCategory(Long id) {
        Optional<Category> category = categoryRepository.findById(id);
        if (category.isEmpty()) {
            log.warn("category {} not found", id);
            throw new CategoryNotFoundException(id);
        }
        return category.get();
    }

    private Supplier getSupplier(Long id) {
        Optional<Supplier> supplier = supplierRepository.findById(id);
        if (supplier.isEmpty()) {
            log.warn("supplier {} not found", id);
            throw new SupplierNotFoundException(id);
        }
        return supplier.get();
    }

    private ProductDto toDto(Product product) {
        return new ProductDto(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getStock(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getSupplier().getId(),
                product.getSupplier().getName());
    }

    private List<ProductDto> toDtos(List<Product> products) {
        List<ProductDto> result = new ArrayList<>();
        for (Product product : products) {
            result.add(toDto(product));
        }
        return result;
    }
}
