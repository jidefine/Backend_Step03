package com.ecommerce.order.application;

import com.ecommerce.order.domain.model.Order;
import com.ecommerce.order.domain.repository.OrderRepository;
import io.micrometer.observation.annotation.Observed;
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

    /** @Observed: 이 메서드 실행 구간이 "create order" 라는 이름의 Span 으로 기록된다. */
    @Observed(name = "order.create", contextualName = "create order")
    @Transactional
    public Order createOrder(Long userId, Long productId, int quantity) {
        Order order = orderRepository.save(Order.create(userId, productId, quantity));
        order.markCreated();
        order.pullDomainEvents().forEach(eventPublisher::publishEvent);
        return order;
    }

    @Observed(name = "order.get", contextualName = "get order")
    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
