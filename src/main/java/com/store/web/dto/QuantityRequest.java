package com.store.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record QuantityRequest(

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be between 1 and 1000")
        @Max(value = 1000, message = "quantity must be between 1 and 1000")
        Integer quantity
) {
}
