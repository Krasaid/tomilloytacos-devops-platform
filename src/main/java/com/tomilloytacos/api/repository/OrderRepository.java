package com.tomilloytacos.api.repository;

import com.tomilloytacos.api.domain.Order;
import com.tomilloytacos.api.domain.OrderStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items", "items.menuItem"})
    Optional<Order> findWithItemsById(Long id);

    @EntityGraph(attributePaths = {"items", "items.menuItem"})
    Optional<Order> findWithItemsByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"items", "items.menuItem"})
    List<Order> findAllByStatusInOrderByCreatedAtAscIdAsc(Collection<OrderStatus> statuses);
}
