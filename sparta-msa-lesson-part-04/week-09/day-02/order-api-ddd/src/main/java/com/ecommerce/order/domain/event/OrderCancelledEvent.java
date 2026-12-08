package com.ecommerce.order.domain.event;

import java.time.LocalDateTime;

public record OrderCancelledEvent(Long orderId, String reason, LocalDateTime occurredAt) {
}
