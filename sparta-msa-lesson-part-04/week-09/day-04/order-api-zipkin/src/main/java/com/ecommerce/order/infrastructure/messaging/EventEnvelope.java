package com.ecommerce.order.infrastructure.messaging;

import java.time.LocalDateTime;

/** 3일차와 같은 메시지 계약 */
public record EventEnvelope(
        String eventId,
        String eventType,
        int eventVersion,
        String aggregateType,
        String aggregateId,
        LocalDateTime occurredAt,
        OrderPayload payload
) {
    public record OrderPayload(Long orderId, Long userId, Long productId, int quantity, String reason) {
    }
}
