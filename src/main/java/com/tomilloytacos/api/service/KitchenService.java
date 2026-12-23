package com.tomilloytacos.api.service;

import com.tomilloytacos.api.domain.Order;
import com.tomilloytacos.api.domain.OrderStatus;
import com.tomilloytacos.api.repository.OrderRepository;
import com.tomilloytacos.api.web.dto.OrderResponse;
import com.tomilloytacos.api.web.error.InvalidOrderTransitionException;
import com.tomilloytacos.api.web.error.ResourceNotFoundException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KitchenService {

    private static final Logger log = LoggerFactory.getLogger(KitchenService.class);
    private static final Set<OrderStatus> ACTIVE_QUEUE_STATUSES = EnumSet.of(
            OrderStatus.RECEIVED,
            OrderStatus.PREPARING,
            OrderStatus.READY
    );

    private final OrderRepository orderRepository;

    public KitchenService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getActiveQueue() {
        return orderRepository.findAllByStatusInOrderByCreatedAtAscIdAsc(ACTIVE_QUEUE_STATUSES)
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus targetStatus) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        MDC.put("orderId", String.valueOf(order.getId()));

        OrderStatus currentStatus = order.getStatus();
        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidOrderTransitionException(
                    "Invalid order status transition from " + currentStatus + " to " + targetStatus
            );
        }

        order.setStatus(targetStatus);
        Order saved = orderRepository.save(order);
        log.info("Transitioned order id={} from={} to={}", saved.getId(), currentStatus, targetStatus);
        return OrderResponse.from(saved);
    }
}
