package com.ecommerce.order.application;

import com.ecommerce.order.application.command.PlaceOrderCommand;
import com.ecommerce.order.domain.event.OrderCancelledEvent;
import com.ecommerce.order.domain.event.OrderPlacedEvent;
import com.ecommerce.order.domain.model.Order;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 커맨드 → 애그리거트 → 도메인 이벤트 흐름을 코드로 확인한다.
 *
 * | 이벤트        | 커맨드                   | 애그리거트 |
 * | 주문이 생성됨 | 주문을 생성한다(PlaceOrder) | Order      |
 * | 주문이 취소됨 | 주문을 취소한다(CancelOrder)| Order      |
 *
 * 커맨드(응용 서비스 호출) → 애그리거트(Order)가 규칙을 검증하고 상태를 바꿈 → 과거형 도메인 이벤트 발행
 */
@SpringBootTest
@RecordApplicationEvents
class PlaceOrderEventTest {

    @Autowired
    OrderService orderService;

    @Autowired
    ApplicationEvents events;

    @Test
    @DisplayName("PlaceOrder 커맨드를 실행하면 Order 애그리거트가 '주문이 생성됨(OrderPlacedEvent)' 이벤트를 발행한다")
    void placeOrderCommandRaisesOrderPlacedEvent() {
        PlaceOrderCommand placeOrder = new PlaceOrderCommand(1L,
                List.of(new PlaceOrderCommand.Line(2L, 1), new PlaceOrderCommand.Line(1L, 2)),
                "06236", "서울시 강남구 테헤란로 1", "10층");

        Order order = orderService.placeOrder(placeOrder);

        assertThat(events.stream(OrderPlacedEvent.class))
                .singleElement()
                .satisfies(event -> {
                    assertThat(event.orderId()).isEqualTo(order.getId());
                    assertThat(event.userId()).isEqualTo(1L);
                    assertThat(event.totalAmount()).isEqualByComparingTo(BigDecimal.valueOf(35_000));
                });
    }

    @Test
    @DisplayName("CancelOrder 커맨드를 실행하면 '주문이 취소됨(OrderCancelledEvent)' 이벤트가 이어서 발행된다")
    void cancelOrderCommandRaisesOrderCancelledEvent() {
        Order order = orderService.placeOrder(new PlaceOrderCommand(1L,
                List.of(new PlaceOrderCommand.Line(1L, 1)), "06236", "서울시 강남구 테헤란로 1", null));

        orderService.cancelOrder(order.getId(), "단순 변심");

        assertThat(events.stream(OrderCancelledEvent.class))
                .singleElement()
                .satisfies(event -> assertThat(event.reason()).isEqualTo("단순 변심"));
    }
}
