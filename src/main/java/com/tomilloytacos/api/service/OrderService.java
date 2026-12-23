package com.tomilloytacos.api.service;

import com.tomilloytacos.api.domain.MenuItem;
import com.tomilloytacos.api.domain.Order;
import com.tomilloytacos.api.domain.OrderItem;
import com.tomilloytacos.api.domain.OrderStatus;
import com.tomilloytacos.api.repository.MenuItemRepository;
import com.tomilloytacos.api.repository.OrderRepository;
import com.tomilloytacos.api.web.dto.CreateOrderItemRequest;
import com.tomilloytacos.api.web.dto.CreateOrderRequest;
import com.tomilloytacos.api.web.dto.OrderResponse;
import com.tomilloytacos.api.web.error.ItemUnavailableException;
import com.tomilloytacos.api.web.error.ResourceNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final MenuItemRepository menuItemRepository;
    private final TransactionTemplate transactionTemplate;

    public OrderService(
            OrderRepository orderRepository,
            MenuItemRepository menuItemRepository,
            TransactionTemplate transactionTemplate
    ) {
        this.orderRepository = orderRepository;
        this.menuItemRepository = menuItemRepository;
        this.transactionTemplate = transactionTemplate;
    }

    public record CreateOrderResult(OrderResponse order, boolean created) {
    }

    public CreateOrderResult createOrder(CreateOrderRequest request) {
        String idempotencyKey = request.idempotencyKey().trim();

        Optional<Order> existing = findByIdempotencyKeyReadOnly(idempotencyKey);
        if (existing.isPresent()) {
            Order order = existing.get();
            MDC.put("orderId", String.valueOf(order.getId()));
            log.info("Idempotent replay for order id={}", order.getId());
            return new CreateOrderResult(OrderResponse.from(order), false);
        }

        try {
            OrderResponse createdOrder = transactionTemplate.execute(status -> createOrderInternal(request, idempotencyKey));
            return new CreateOrderResult(createdOrder, true);
        } catch (DataIntegrityViolationException ex) {
            Optional<Order> concurrentOrder = findByIdempotencyKeyReadOnly(idempotencyKey);
            if (concurrentOrder.isPresent()) {
                Order order = concurrentOrder.get();
                MDC.put("orderId", String.valueOf(order.getId()));
                log.info("Concurrent idempotent replay for order id={}", order.getId());
                return new CreateOrderResult(OrderResponse.from(order), false);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        Order order = orderRepository.findWithItemsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
        MDC.put("orderId", String.valueOf(order.getId()));
        return OrderResponse.from(order);
    }

    private Optional<Order> findByIdempotencyKeyReadOnly(String idempotencyKey) {
        return transactionTemplate.execute(status -> {
            status.setRollbackOnly();
            return orderRepository.findWithItemsByIdempotencyKey(idempotencyKey);
        });
    }

    private OrderResponse createOrderInternal(CreateOrderRequest request, String idempotencyKey) {
        Optional<Order> existing = orderRepository.findWithItemsByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            Order order = existing.get();
            MDC.put("orderId", String.valueOf(order.getId()));
            return OrderResponse.from(order);
        }

        Map<Long, Integer> requestedQuantities = new LinkedHashMap<>();
        for (CreateOrderItemRequest itemRequest : request.items()) {
            requestedQuantities.merge(itemRequest.menuItemId(), itemRequest.quantity(), Integer::sum);
        }

        Map<Long, MenuItem> menuItemsById = menuItemRepository.findAllById(requestedQuantities.keySet())
                .stream()
                .collect(Collectors.toMap(MenuItem::getId, Function.identity()));

        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        Order order = new Order(
                request.customerName().trim(),
                OrderStatus.RECEIVED,
                total,
                idempotencyKey
        );

        for (Map.Entry<Long, Integer> entry : requestedQuantities.entrySet()) {
            Long menuItemId = entry.getKey();
            int quantity = entry.getValue();

            MenuItem menuItem = menuItemsById.get(menuItemId);
            if (menuItem == null) {
                throw new ResourceNotFoundException("Menu item not found: " + menuItemId);
            }
            if (!menuItem.isAvailable()) {
                throw new ItemUnavailableException("Menu item is not available: " + menuItem.getName());
            }

            BigDecimal unitPrice = menuItem.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
            total = total.add(lineTotal);

            order.addItem(new OrderItem(menuItem, quantity, unitPrice));
        }

        Order finalizedOrder = new Order(
                order.getCustomerName(),
                OrderStatus.RECEIVED,
                total.setScale(2, RoundingMode.HALF_UP),
                idempotencyKey
        );
        for (OrderItem item : order.getItems()) {
            finalizedOrder.addItem(new OrderItem(item.getMenuItem(), item.getQuantity(), item.getUnitPrice()));
        }

        Order saved = orderRepository.saveAndFlush(finalizedOrder);
        MDC.put("orderId", String.valueOf(saved.getId()));
        log.info("Created order id={} status={} total={}", saved.getId(), saved.getStatus(), saved.getTotal());
        return OrderResponse.from(saved);
    }
}
