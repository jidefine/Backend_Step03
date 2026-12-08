package com.ecommerce.user.event;

import com.ecommerce.user.config.KafkaTopicConfig;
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
public class UserEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishValidated(OrderSagaEvent source) {
        publish(source, "USER_VALIDATED", null);
    }

    public void publishValidationFailed(OrderSagaEvent source, String reason) {
        publish(source, "USER_VALIDATION_FAILED", reason);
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
            kafkaTemplate.send(KafkaTopicConfig.USER_EVENT_TOPIC, String.valueOf(event.getOrderId()), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("User 이벤트 발행 실패: eventType={}, orderId={}", eventType, event.getOrderId(), ex);
                            return;
                        }
                        log.info("User 이벤트 발행 성공: eventType={}, orderId={}, partition={}",
                                eventType, event.getOrderId(), result.getRecordMetadata().partition());
                    });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("User 이벤트 직렬화 실패", e);
        }
    }
}
