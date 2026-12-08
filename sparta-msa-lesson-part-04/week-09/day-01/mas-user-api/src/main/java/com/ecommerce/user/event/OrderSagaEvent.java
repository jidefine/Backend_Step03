package com.ecommerce.user.event;

import lombok.Data;

/**
 * 주문 Saga 에 참여하는 서비스들이 주고받는 메시지 계약(Contract).
 * 서비스끼리 코드를 공유하지 않으므로 Order / Product 서비스에도 같은 모양의 클래스가 존재한다.
 */
@Data
public class OrderSagaEvent {
    private String eventId;
    private String eventType;
    private Long orderId;
    private Long userId;
    private Long productId;
    private Integer quantity;
    private String reason;
}
