package com.tomilloytacos.api.service;

import com.tomilloytacos.api.domain.OrderStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusTransitionTest {

    @Test
    void allowsValidKitchenTransitions() {
        assertThat(OrderStatus.RECEIVED.canTransitionTo(OrderStatus.PREPARING)).isTrue();
        assertThat(OrderStatus.RECEIVED.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.READY)).isTrue();
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.READY.canTransitionTo(OrderStatus.DELIVERED)).isTrue();
    }

    @Test
    void rejectsInvalidKitchenTransitions() {
        assertThat(OrderStatus.RECEIVED.canTransitionTo(OrderStatus.READY)).isFalse();
        assertThat(OrderStatus.RECEIVED.canTransitionTo(OrderStatus.DELIVERED)).isFalse();
        assertThat(OrderStatus.RECEIVED.canTransitionTo(OrderStatus.RECEIVED)).isFalse();

        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.RECEIVED)).isFalse();
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.DELIVERED)).isFalse();

        assertThat(OrderStatus.READY.canTransitionTo(OrderStatus.CANCELLED)).isFalse();
        assertThat(OrderStatus.READY.canTransitionTo(OrderStatus.PREPARING)).isFalse();

        assertThat(OrderStatus.DELIVERED.canTransitionTo(OrderStatus.CANCELLED)).isFalse();
        assertThat(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.PREPARING)).isFalse();
        assertThat(OrderStatus.RECEIVED.canTransitionTo(null)).isFalse();
    }
}
