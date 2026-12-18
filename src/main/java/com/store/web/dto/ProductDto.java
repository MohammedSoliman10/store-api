package com.store.web.dto;

public record ProductDto(
        Long id,
        String name,
        int price,
        int stock,
        Long categoryId,
        String categoryName,
        Long supplierId,
        String supplierName
) {
}
