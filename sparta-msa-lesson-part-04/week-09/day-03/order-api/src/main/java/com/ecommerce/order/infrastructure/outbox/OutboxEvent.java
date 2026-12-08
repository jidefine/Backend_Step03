package com.ecommerce.order.infrastructure.outbox;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Transactional Outbox 테이블.
 * 비즈니스 데이터와 "보낼 메시지"를 같은 DB 트랜잭션으로 저장해 두고, 별도의 릴레이가 Kafka 로 전달한다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "outbox_events", indexes = @Index(name = "idx_outbox_status_id", columnList = "status, id"))
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String eventId;

    private String aggregateType;
    private String aggregateId;
    private String eventType;
    private String topic;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    private OutboxStatus status;

    private int attemptCount;
    private String lastError;
    private LocalDateTime createdAt;
    private LocalDateTime publishedAt;

    public OutboxEvent(String eventId, String aggregateType, String aggregateId, String eventType,
                       String topic, String payload) {
        this.eventId = eventId;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.topic = topic;
        this.payload = payload;
        this.status = OutboxStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public void markPublished() {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = LocalDateTime.now();
    }

    /** 일시적 오류(브로커 장애 등): PENDING 을 유지하고 다음 주기에 다시 시도한다. */
    public void markRetry(String error) {
        this.attemptCount++;
        this.lastError = error;
    }

    /** 재시도해도 소용없는 오류(메시지 크기 초과, 직렬화 오류 등): 운영자가 확인하도록 FAILED 로 격리한다. */
    public void markFailed(String error) {
        this.attemptCount++;
        this.lastError = error;
        this.status = OutboxStatus.FAILED;
    }
}
