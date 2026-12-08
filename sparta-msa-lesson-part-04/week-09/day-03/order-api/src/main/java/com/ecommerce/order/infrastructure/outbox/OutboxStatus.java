package com.ecommerce.order.infrastructure.outbox;

public enum OutboxStatus {
    PENDING,    // 아직 Kafka 로 보내지 않음
    PUBLISHED,  // 발행 완료
    FAILED      // 재시도해도 소용없는 오류 → 운영자 확인 필요
}
