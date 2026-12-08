package com.ecommerce.order.infrastructure.event;

import com.ecommerce.order.domain.event.OrderCancelledEvent;
import com.ecommerce.order.domain.event.OrderCompletedEvent;
import com.ecommerce.order.domain.event.OrderPlacedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 도메인 이벤트 핸들러. 트랜잭션이 "커밋된 뒤"에만 실행된다.
 * 이 예제는 서비스 디스커버리에 집중하기 위해 로그만 남긴다. (Kafka 발행은 day-03/order-api 예제 참고)
 */
@Slf4j
@Component
public class OrderEventLogger {

    @TransactionalEventListener
    public void on(OrderPlacedEvent event) {
        log.info("[도메인 이벤트] 주문 접수됨: {}", event);
    }

    @TransactionalEventListener
    public void on(OrderCompletedEvent event) {
        log.info("[도메인 이벤트] 주문 확정됨: {}", event);
    }

    @TransactionalEventListener
    public void on(OrderCancelledEvent event) {
        log.info("[도메인 이벤트] 주문 취소됨: {}", event);
    }
}
