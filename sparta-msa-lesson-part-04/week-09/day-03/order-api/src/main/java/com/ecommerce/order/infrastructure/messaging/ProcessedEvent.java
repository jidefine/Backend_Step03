package com.ecommerce.order.infrastructure.messaging;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 컨슈머 멱등성 테이블: "이 컨슈머 그룹이 이 eventId 를 이미 처리했다"를 기록한다.
 * (event_id, consumer_group) UNIQUE 제약이 동시에 들어온 중복 메시지까지 막아 준다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "processed_events",
        uniqueConstraints = @UniqueConstraint(name = "uk_processed_event", columnNames = {"event_id", "consumer_group"}))
public class ProcessedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;

    @Column(name = "consumer_group", nullable = false, length = 100)
    private String consumerGroup;

    private LocalDateTime processedAt;

    public ProcessedEvent(String eventId, String consumerGroup) {
        this.eventId = eventId;
        this.consumerGroup = consumerGroup;
        this.processedAt = LocalDateTime.now();
    }
}
