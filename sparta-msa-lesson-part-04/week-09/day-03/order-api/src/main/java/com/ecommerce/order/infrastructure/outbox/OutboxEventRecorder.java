package com.ecommerce.order.infrastructure.outbox;

import com.ecommerce.order.domain.event.OrderCancelledEvent;
import com.ecommerce.order.domain.event.OrderDomainEvent;
import com.ecommerce.order.infrastructure.messaging.EventEnvelope;
import com.ecommerce.order.infrastructure.messaging.KafkaTopics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * 도메인 이벤트 → Outbox 레코드 변환기.
 * @EventListener 는 발행한 쪽과 "같은 스레드, 같은 트랜잭션"에서 실행된다.
 * MANDATORY 로 지정해 트랜잭션 밖에서 호출되면 아예 실패하게 만들어, 주문과 이벤트가 항상 함께 커밋되도록 강제한다.
 */
@Component
@RequiredArgsConstructor
public class OutboxEventRecorder {

    private static final int EVENT_VERSION = 1;

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(OrderDomainEvent event) {
        String reason = event instanceof OrderCancelledEvent cancelled ? cancelled.reason() : null;
        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID().toString(),
                event.eventType(),
                EVENT_VERSION,
                "ORDER",
                String.valueOf(event.orderId()),
                event.occurredAt(),
                new EventEnvelope.OrderPayload(event.orderId(), event.userId(), event.productId(), event.quantity(), reason));

        outboxEventRepository.save(new OutboxEvent(
                envelope.eventId(),
                envelope.aggregateType(),
                envelope.aggregateId(),
                envelope.eventType(),
                KafkaTopics.ORDER_EVENT,
                toJson(envelope)));
    }

    private String toJson(EventEnvelope envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("이벤트 직렬화 실패: " + envelope, e);
        }
    }
}
