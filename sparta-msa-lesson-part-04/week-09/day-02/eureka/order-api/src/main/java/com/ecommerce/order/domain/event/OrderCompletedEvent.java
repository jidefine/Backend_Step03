package com.ecommerce.order.domain.event;

import java.time.LocalDateTime;

public record OrderCompletedEvent(Long orderId, LocalDateTime occurredAt) {
}
