package com.ecommerce.order.domain.event;

import java.time.LocalDateTime;

/** 주문 애그리거트에서 발생하는 도메인 이벤트의 공통 형태 */
public sealed interface OrderDomainEvent permits OrderCreatedEvent, OrderCancelledEvent {

    String eventType();

    Long orderId();

    Long userId();

    Long productId();

    int quantity();

    LocalDateTime occurredAt();
}
