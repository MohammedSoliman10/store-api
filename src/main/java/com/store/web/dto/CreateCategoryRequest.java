package com.store.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(

        @NotBlank(message = "name is required")
        @Size(max = 60, message = "name must be at most 60 characters")
        String name
) {
}
