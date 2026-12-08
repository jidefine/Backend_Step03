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
public class ProductEventListener {

    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "product-event", groupId = "${spring.application.name}")
    public void handleProductEvent(String message) throws Exception {
        OrderSagaEvent event = objectMapper.readValue(message, OrderSagaEvent.class);
        log.info("Product 이벤트 수신: {}", event);

        switch (event.getEventType()) {
            case "PRODUCT_RESERVED" -> orderService.completeOrder(event.getOrderId());
            // 재고 예약 실패 → 보상 트랜잭션(주문 취소)
            case "PRODUCT_RESERVE_FAILED" -> orderService.cancelOrder(event.getOrderId(), event.getReason());
            default -> log.debug("처리 대상이 아닌 이벤트: {}", event.getEventType());
        }
    }
}
