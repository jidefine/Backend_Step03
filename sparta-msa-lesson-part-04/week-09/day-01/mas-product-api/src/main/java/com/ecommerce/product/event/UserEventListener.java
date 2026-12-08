package com.ecommerce.product.event;

import com.ecommerce.product.exception.StockReserveException;
import com.ecommerce.product.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * User 서비스가 사용자 검증을 끝내고 발행한 USER_VALIDATED 이벤트를 받아 재고를 예약한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventListener {

    private final ProductService productService;
    private final ProductEventPublisher productEventPublisher;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "user-event", groupId = "${spring.application.name}")
    public void handleUserEvent(String message) throws Exception {
        OrderSagaEvent event = objectMapper.readValue(message, OrderSagaEvent.class);
        log.info("User 이벤트 수신: {}", event);

        if (!"USER_VALIDATED".equals(event.getEventType())) {
            return;
        }

        try {
            productService.reserveStock(event.getProductId(), event.getQuantity());
            productEventPublisher.publishReserved(event);
        } catch (StockReserveException e) {
            productEventPublisher.publishReserveFailed(event, e.getMessage());
        }
    }
}
