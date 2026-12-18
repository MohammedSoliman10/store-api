package com.store.repository;

import com.store.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByCategoryId(Long categoryId);

    long countByCategoryId(Long categoryId);

    boolean existsBySupplierId(Long supplierId);

    long countBySupplierId(Long supplierId);

    List<Product> findByCategoryId(Long categoryId);

    List<Product> findBySupplierId(Long supplierId);
}
