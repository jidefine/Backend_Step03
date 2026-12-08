package com.ecommerce.order.application;

import com.ecommerce.order.domain.model.Order;
import com.ecommerce.order.domain.repository.OrderRepository;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * @Timed: 메서드 실행 시간을 Timer 메트릭(order.create.duration)으로 기록한다.
     * histogram=true → Prometheus 에서 histogram_quantile() 로 p95, p99 를 계산할 수 있는 버킷이 생성된다.
     */
    @Timed(value = "order.create.duration", description = "주문 생성 처리 시간", histogram = true)
    @Transactional
    public Order createOrder(Long userId, Long productId, int quantity) {
        Order order = orderRepository.save(Order.create(userId, productId, quantity));
        order.markCreated();
        order.pullDomainEvents().forEach(eventPublisher::publishEvent);
        return order;
    }

    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
