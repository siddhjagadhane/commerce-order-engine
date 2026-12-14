package com.siddharth.commerce_order_engine.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max= 150, message = "Product name must not exceed 150 characters")
        String name,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        BigDecimal price,

        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock quantity can not be negative")
        Integer stockQuantity,

        @NotBlank(message = "Category is required")
        @Size(max = 60, message = "Category must not exceed 60 characters")
        String category
) {}
