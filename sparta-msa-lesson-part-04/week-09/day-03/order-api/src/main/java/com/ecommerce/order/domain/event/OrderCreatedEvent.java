package com.ecommerce.order.domain.event;

import java.time.LocalDateTime;

public record OrderCreatedEvent(Long orderId, Long userId, Long productId, int quantity, LocalDateTime occurredAt)
        implements OrderDomainEvent {

    @Override
    public String eventType() {
        return "ORDER_CREATED";
    }
}
