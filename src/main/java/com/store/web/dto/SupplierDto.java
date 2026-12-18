package com.store.web.dto;

public record SupplierDto(
        Long id,
        String name,
        String phone,
        String city
) {
}
