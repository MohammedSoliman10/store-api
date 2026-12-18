package com.store.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSupplierRequest(

        @NotBlank(message = "name is required")
        @Size(max = 255, message = "name must be at most 255 characters")
        String name,

        @Size(max = 20, message = "phone must be at most 20 characters")
        String phone,

        @NotBlank(message = "city is required")
        @Size(max = 60, message = "city must be at most 60 characters")
        String city
) {
}
