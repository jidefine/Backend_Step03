package com.ecommerce.order.event;

import com.ecommerce.order.config.KafkaTopicConfig;
import com.ecommerce.order.model.Order;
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
public class OrderEventPublisher {

    public static final String ORDER_CREATED = "ORDER_CREATED";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishOrderCreated(Order order) {
        OrderSagaEvent event = new OrderSagaEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType(ORDER_CREATED);
        event.setOrderId(order.getId());
        event.setUserId(order.getUserId());
        event.setProductId(order.getProductId());
        event.setQuantity(order.getQuantity());

        try {
            String payload = objectMapper.writeValueAsString(event);
            // Key = orderId → 같은 주문의 이벤트는 항상 같은 파티션으로 들어가 순서가 보장된다.
            kafkaTemplate.send(KafkaTopicConfig.ORDER_EVENT_TOPIC, String.valueOf(order.getId()), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("주문 이벤트 발행 실패: orderId={}", order.getId(), ex);
                            return;
                        }
                        log.info("주문 이벤트 발행 성공: topic={}, partition={}, offset={}, orderId={}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset(),
                                order.getId());
                    });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("주문 이벤트 직렬화 실패", e);
        }
    }
}
