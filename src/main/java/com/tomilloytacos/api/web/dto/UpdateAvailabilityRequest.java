package com.tomilloytacos.api.web.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateAvailabilityRequest(
        @NotNull(message = "available is required")
        Boolean available
) {
}
