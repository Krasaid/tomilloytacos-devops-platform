package com.tomilloytacos.api.repository;

import com.tomilloytacos.api.domain.MenuCategory;
import com.tomilloytacos.api.domain.MenuItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findAllByOrderByIdAsc();

    List<MenuItem> findAllByAvailableTrueOrderByIdAsc();

    List<MenuItem> findAllByCategoryOrderByIdAsc(MenuCategory category);

    List<MenuItem> findAllByCategoryAndAvailableTrueOrderByIdAsc(MenuCategory category);
}
