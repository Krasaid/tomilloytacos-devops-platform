package com.tomilloytacos.api.web.dto;

import com.tomilloytacos.api.domain.MenuCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateMenuItemRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must not exceed 150 characters")
        String name,

        @NotNull(message = "category is required")
        MenuCategory category,

        @NotNull(message = "price is required")
        @DecimalMin(value = "0.00", message = "price must be greater than or equal to 0")
        @Digits(integer = 8, fraction = 2, message = "price must have at most 8 integer digits and 2 decimals")
        BigDecimal price,

        Boolean available
) {
}
