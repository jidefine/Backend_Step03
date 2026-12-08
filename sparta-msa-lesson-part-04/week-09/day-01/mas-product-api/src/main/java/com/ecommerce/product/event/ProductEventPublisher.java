package com.ecommerce.product.event;

import com.ecommerce.product.config.KafkaTopicConfig;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishReserved(OrderSagaEvent source) {
        publish(source, "PRODUCT_RESERVED", null);
    }

    public void publishReserveFailed(OrderSagaEvent source, String reason) {
        publish(source, "PRODUCT_RESERVE_FAILED", reason);
    }

    private void publish(OrderSagaEvent source, String eventType, String reason) {
        OrderSagaEvent event = new OrderSagaEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType(eventType);
        event.setOrderId(source.getOrderId());
        event.setUserId(source.getUserId());
        event.setProductId(source.getProductId());
        event.setQuantity(source.getQuantity());
        event.setReason(reason);

        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(KafkaTopicConfig.PRODUCT_EVENT_TOPIC, String.valueOf(event.getOrderId()), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Product 이벤트 발행 실패: eventType={}, orderId={}", eventType, event.getOrderId(), ex);
                            return;
                        }
                        log.info("Product 이벤트 발행 성공: eventType={}, orderId={}, partition={}",
                                eventType, event.getOrderId(), result.getRecordMetadata().partition());
                    });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Product 이벤트 직렬화 실패", e);
        }
    }
}
