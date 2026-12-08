package com.ecommerce.order.domain.event;

import java.time.LocalDateTime;

public record OrderCancelledEvent(Long orderId, Long userId, Long productId, int quantity, String reason,
                                  LocalDateTime occurredAt) implements OrderDomainEvent {

    @Override
    public String eventType() {
        return "ORDER_CANCELLED";
    }
}
