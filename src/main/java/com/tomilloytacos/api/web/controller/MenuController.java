package com.tomilloytacos.api.web.controller;

import com.tomilloytacos.api.domain.MenuCategory;
import com.tomilloytacos.api.service.MenuService;
import com.tomilloytacos.api.web.dto.CreateMenuItemRequest;
import com.tomilloytacos.api.web.dto.MenuItemResponse;
import com.tomilloytacos.api.web.dto.UpdateAvailabilityRequest;
import com.tomilloytacos.api.web.filter.ApiKeyAuthFilter;
import com.tomilloytacos.api.web.filter.StaffApiKeyAuthenticator;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/menu")
public class MenuController {

    private final MenuService menuService;
    private final StaffApiKeyAuthenticator staffApiKeyAuthenticator;

    public MenuController(MenuService menuService, StaffApiKeyAuthenticator staffApiKeyAuthenticator) {
        this.menuService = menuService;
        this.staffApiKeyAuthenticator = staffApiKeyAuthenticator;
    }

    @GetMapping
    public List<MenuItemResponse> listMenu(
            @RequestParam(required = false) MenuCategory category,
            @RequestParam(defaultValue = "false") boolean includeUnavailable,
            @RequestHeader(value = ApiKeyAuthFilter.API_KEY_HEADER, required = false) String apiKey
    ) {
        if (includeUnavailable) {
            staffApiKeyAuthenticator.requireValid(apiKey);
        }
        return menuService.listMenu(category, includeUnavailable);
    }

    @PostMapping
    public ResponseEntity<MenuItemResponse> createMenuItem(@Valid @RequestBody CreateMenuItemRequest request) {
        MenuItemResponse created = menuService.createMenuItem(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}/availability")
    public MenuItemResponse updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAvailabilityRequest request
    ) {
        return menuService.updateAvailability(id, request.available());
    }
}
