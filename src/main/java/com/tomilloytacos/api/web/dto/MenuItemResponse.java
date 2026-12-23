package com.tomilloytacos.api.web.dto;

import com.tomilloytacos.api.domain.MenuCategory;
import com.tomilloytacos.api.domain.MenuItem;
import java.math.BigDecimal;
import java.time.Instant;

public record MenuItemResponse(
        Long id,
        String name,
        MenuCategory category,
        BigDecimal price,
        boolean available,
        Instant updatedAt
) {
    public static MenuItemResponse from(MenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getName(),
                item.getCategory(),
                item.getPrice(),
                item.isAvailable(),
                item.getUpdatedAt()
        );
    }
}
