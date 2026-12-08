package com.ecommerce.order.infrastructure.messaging;

import java.time.LocalDateTime;

/**
 * Kafka 로 주고받는 메시지 계약(Contract).
 *  - eventId      : 이벤트 고유 ID. 컨슈머가 중복 처리를 걸러내는 "멱등키" 로 사용한다.
 *  - eventType    : 이벤트 종류 (ORDER_CREATED, ORDER_CANCELLED)
 *  - eventVersion : 페이로드 스키마 버전. 필드가 바뀌어도 구버전 컨슈머가 깨지지 않게 관리한다.
 *  - aggregateId  : 메시지 Key 로도 사용 → 같은 주문의 이벤트는 같은 파티션 = 순서 보장
 *  - occurredAt   : 이벤트 발생 시각 (순서 역전 판단에 사용 가능)
 */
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
