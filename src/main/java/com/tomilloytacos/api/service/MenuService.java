package com.tomilloytacos.api.service;

import com.tomilloytacos.api.domain.MenuCategory;
import com.tomilloytacos.api.domain.MenuItem;
import com.tomilloytacos.api.repository.MenuItemRepository;
import com.tomilloytacos.api.web.dto.CreateMenuItemRequest;
import com.tomilloytacos.api.web.dto.MenuItemResponse;
import com.tomilloytacos.api.web.error.ResourceNotFoundException;
import java.math.RoundingMode;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenuService {

    private static final Logger log = LoggerFactory.getLogger(MenuService.class);

    private final MenuItemRepository menuItemRepository;

    public MenuService(MenuItemRepository menuItemRepository) {
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> listMenu(MenuCategory category, boolean includeUnavailable) {
        List<MenuItem> items;
        if (category != null) {
            items = includeUnavailable
                    ? menuItemRepository.findAllByCategoryOrderByIdAsc(category)
                    : menuItemRepository.findAllByCategoryAndAvailableTrueOrderByIdAsc(category);
        } else {
            items = includeUnavailable
                    ? menuItemRepository.findAllByOrderByIdAsc()
                    : menuItemRepository.findAllByAvailableTrueOrderByIdAsc();
        }
        return items.stream().map(MenuItemResponse::from).toList();
    }

    @Transactional
    public MenuItemResponse createMenuItem(CreateMenuItemRequest request) {
        boolean available = request.available() == null || request.available();
        MenuItem item = new MenuItem(
                request.name().trim(),
                request.category(),
                request.price().setScale(2, RoundingMode.HALF_UP),
                available
        );
        MenuItem saved = menuItemRepository.save(item);
        log.info("Created menu item id={} name={} category={}", saved.getId(), saved.getName(), saved.getCategory());
        return MenuItemResponse.from(saved);
    }

    @Transactional
    public MenuItemResponse updateAvailability(Long id, boolean available) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found: " + id));
        item.setAvailable(available);
        MenuItem saved = menuItemRepository.save(item);
        log.info("Updated menu item availability id={} available={}", saved.getId(), saved.isAvailable());
        return MenuItemResponse.from(saved);
    }
}
