package com.ecommerce.order.infrastructure.metrics;

import com.ecommerce.order.domain.event.OrderCreatedEvent;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 비즈니스 메트릭.
 * 도메인 이벤트를 구독해 메트릭을 올리므로 도메인 / 응용 계층은 Micrometer 를 몰라도 된다.
 * AFTER_COMMIT 이므로 롤백된 주문은 집계되지 않는다.
 *
 * Prometheus 노출 이름: order_created_count_total, order_quantity_count / _sum / _max
 */
@Component
public class OrderMetrics {

    private final Counter orderCreatedCounter;
    private final DistributionSummary orderQuantity;

    public OrderMetrics(MeterRegistry registry) {
        this.orderCreatedCounter = Counter.builder("order.created.count")
                .description("생성된 주문 수")
                .register(registry);
        this.orderQuantity = DistributionSummary.builder("order.quantity")
                .description("주문 1건당 수량")
                .register(registry);
    }

    @TransactionalEventListener
    public void on(OrderCreatedEvent event) {
        orderCreatedCounter.increment();
        orderQuantity.record(event.quantity());
    }
}
