package com.ecommerce.order.infrastructure.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final ObjectMapper objectMapper;

    @Observed(name = "order.event.consume", contextualName = "consume order event")
    @KafkaListener(topics = KafkaConfig.ORDER_EVENT, groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, String> record) throws JsonProcessingException {
        EventEnvelope event = objectMapper.readValue(record.value(), EventEnvelope.class);
        // 로그 패턴에 traceId/spanId 가 찍히므로, Zipkin 에서 찾은 traceId 로 로그를 바로 검색할 수 있다.
        log.info("주문 이벤트 수신: partition={}, offset={}, eventId={}, eventType={}, orderId={}",
                record.partition(), record.offset(), event.eventId(), event.eventType(), event.payload().orderId());
    }
}
