package com.store.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateProductRequest(

        @NotBlank(message = "name is required")
        @Size(max = 255, message = "name must be at most 255 characters")
        String name,

        @NotNull(message = "price is required")
        @Positive(message = "price must be greater than 0")
        Integer price,

        @NotNull(message = "stock is required")
        @PositiveOrZero(message = "stock must be 0 or more")
        Integer stock,

        @NotNull(message = "categoryId is required")
        Long categoryId,

        @NotNull(message = "supplierId is required")
        Long supplierId
) {
}
