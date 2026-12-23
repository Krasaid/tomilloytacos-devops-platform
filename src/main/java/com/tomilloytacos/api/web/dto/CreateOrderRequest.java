package com.tomilloytacos.api.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "customerName is required")
        @Size(max = 150, message = "customerName must not exceed 150 characters")
        String customerName,

        @NotBlank(message = "idempotencyKey is required")
        @Size(max = 128, message = "idempotencyKey must not exceed 128 characters")
        String idempotencyKey,

        @NotEmpty(message = "items must not be empty")
        @Valid
        List<CreateOrderItemRequest> items
) {
}
