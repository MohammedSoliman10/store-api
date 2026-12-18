package com.store.web.dto;

public record CategoryDto(
        Long id,
        String name,
        int productCount,
        long stockValue
) {
}
