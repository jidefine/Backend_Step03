package com.ecommerce.user.event;

import com.ecommerce.user.exception.NotFoundException;
import com.ecommerce.user.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final UserService userService;
    private final UserEventPublisher userEventPublisher;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-event", groupId = "${spring.application.name}")
    public void handleOrderEvent(String message) throws Exception {
        OrderSagaEvent event = objectMapper.readValue(message, OrderSagaEvent.class);
        log.info("Order 이벤트 수신: {}", event);

        if (!"ORDER_CREATED".equals(event.getEventType())) {
            return;
        }

        try {
            userService.validateUser(event.getUserId());
            userEventPublisher.publishValidated(event);
        } catch (NotFoundException e) {
            // 비즈니스 실패는 "실패 이벤트"로 알려 주문 서비스가 보상 트랜잭션을 실행하게 한다.
            userEventPublisher.publishValidationFailed(event, e.getMessage());
        }
    }
}
