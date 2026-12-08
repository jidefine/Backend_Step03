package com.ecommerce.order.service;

import com.ecommerce.order.dto.CreateOrderRequest;
import com.ecommerce.order.event.OrderEventPublisher;
import com.ecommerce.order.exception.NotFoundException;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderEventPublisher orderEventPublisher;

    /**
     * Saga 1단계 (T1): 주문을 PENDING 으로 저장하고 ORDER_CREATED 이벤트를 발행한다.
     * 이후 User 서비스 → Product 서비스 순서로 이벤트가 이어진다.
     */
    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setUserId(request.userId());
        order.setProductId(request.productId());
        order.setQuantity(request.quantity());
        order.setStatus(OrderStatus.PENDING);

        Order saved = orderRepository.save(order);
        // 주의: DB 커밋과 Kafka 발행이 하나의 원자적 작업이 아니다(Dual Write 문제).
        // 3일차에 Transactional Outbox 패턴으로 이 문제를 해결한다.
        orderEventPublisher.publishOrderCreated(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Order not found: " + id));
    }

    /** Saga 성공 종료: 재고 예약까지 끝나면 주문을 확정한다. */
    @Transactional
    public void completeOrder(Long id) {
        Order order = getOrderById(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            log.warn("PENDING 이 아닌 주문은 완료할 수 없습니다: orderId={}, status={}", id, order.getStatus());
            return;
        }
        order.setStatus(OrderStatus.COMPLETED);
    }

    /** 보상 트랜잭션 (C1): 후속 단계가 실패하면 주문을 취소 상태로 되돌린다. */
    @Transactional
    public void cancelOrder(Long id, String reason) {
        Order order = getOrderById(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            log.warn("PENDING 이 아닌 주문은 취소할 수 없습니다: orderId={}, status={}", id, order.getStatus());
            return;
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason);
    }
}
