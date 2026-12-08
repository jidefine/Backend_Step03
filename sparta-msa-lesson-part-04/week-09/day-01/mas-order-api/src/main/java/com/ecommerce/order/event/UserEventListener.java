package com.ecommerce.order.event;

import com.ecommerce.order.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventListener {

    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "user-event", groupId = "${spring.application.name}")
    public void handleUserEvent(String message) throws Exception {
        OrderSagaEvent event = objectMapper.readValue(message, OrderSagaEvent.class);
        log.info("User 이벤트 수신: {}", event);

        // 사용자 검증 실패 → 보상 트랜잭션(주문 취소)
        if ("USER_VALIDATION_FAILED".equals(event.getEventType())) {
            orderService.cancelOrder(event.getOrderId(), event.getReason());
        }
    }
}
