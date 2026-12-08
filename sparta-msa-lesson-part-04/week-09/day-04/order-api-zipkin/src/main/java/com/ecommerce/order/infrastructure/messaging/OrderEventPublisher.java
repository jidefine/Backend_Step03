package com.ecommerce.order.infrastructure.messaging;

import com.ecommerce.order.domain.event.OrderCreatedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

/**
 * 트랜잭션 커밋 직후, 같은 요청 스레드에서 Kafka 로 이벤트를 보낸다.
 * 요청 스레드의 Trace 컨텍스트가 그대로 이어지므로 HTTP → Kafka → Consumer 가 하나의 Trace 로 묶인다.
 * (3일차의 Outbox 방식은 스케줄러 스레드에서 발행하므로, Trace 를 이으려면 traceparent 를 Outbox 에 함께 저장해야 한다.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Observed(name = "order.event.publish", contextualName = "publish order event")
    @TransactionalEventListener
    public void on(OrderCreatedEvent event) {
        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID().toString(), "ORDER_CREATED", 1, "ORDER", String.valueOf(event.orderId()),
                event.occurredAt(),
                new EventEnvelope.OrderPayload(event.orderId(), event.userId(), event.productId(), event.quantity(), null));

        kafkaTemplate.send(KafkaConfig.ORDER_EVENT, envelope.aggregateId(), toJson(envelope))
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("주문 이벤트 발행 실패: eventId={}", envelope.eventId(), ex);
                        return;
                    }
                    log.info("주문 이벤트 발행 성공: eventId={}, partition={}, offset={}", envelope.eventId(),
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                });
    }

    private String toJson(EventEnvelope envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("이벤트 직렬화 실패", e);
        }
    }
}
