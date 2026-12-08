package com.ecommerce.order.infrastructure.messaging;

import com.ecommerce.order.infrastructure.stats.UserOrderStatsService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * order-event 를 구독해 "사용자별 주문 통계(읽기 모델)"를 갱신하는 컨슈머.
 *
 * Kafka 는 기본적으로 At-Least-Once(최소 한 번) 전달이므로 같은 메시지가 두 번 이상 올 수 있다.
 * 통계를 두 번 더하면 데이터가 틀어지므로, eventId 기반으로 "멱등하게" 처리한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final ObjectMapper objectMapper;
    private final UserOrderStatsService statsService;

    @KafkaListener(topics = KafkaTopics.ORDER_EVENT, groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, String> record, Acknowledgment ack) throws JsonProcessingException {
        EventEnvelope event = objectMapper.readValue(record.value(), EventEnvelope.class);
        log.info("주문 이벤트 수신: partition={}, offset={}, key={}, eventId={}, eventType={}",
                record.partition(), record.offset(), record.key(), event.eventId(), event.eventType());

        if (event.eventId() == null || event.eventType() == null) {
            throw new IllegalArgumentException("eventId / eventType 이 없는 메시지입니다: " + record.value());
        }

        boolean applied = statsService.apply(event);
        log.info(applied ? "이벤트 처리 완료: eventId={}" : "이미 처리한 이벤트라 건너뜀: eventId={}", event.eventId());

        // DB 커밋이 끝난 뒤에 오프셋을 커밋한다. (처리 전 커밋 → 유실, 처리 후 커밋 → 중복 가능 → 멱등 처리로 해결)
        ack.acknowledge();
    }
}
