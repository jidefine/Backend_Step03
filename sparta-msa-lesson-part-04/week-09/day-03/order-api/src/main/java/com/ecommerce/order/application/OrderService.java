package com.ecommerce.order.application;

import com.ecommerce.order.domain.model.Order;
import com.ecommerce.order.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final IdempotencyStore idempotencyStore;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 하나의 로컬 트랜잭션 안에서 다음 세 가지를 함께 커밋한다.
     *   1) 멱등키 기록      (idempotency_keys)
     *   2) 주문 저장        (orders)
     *   3) 발행할 이벤트 기록 (outbox_events)  ← OutboxEventRecorder 가 같은 트랜잭션에서 저장
     * 셋 중 하나라도 실패하면 모두 롤백되므로 "주문은 됐는데 이벤트가 사라지는" 상황이 생기지 않는다.
     */
    @Transactional
    public OrderResult createOrder(String idempotencyKey, CreateOrderCommand command) {
        var stored = idempotencyStore.find(idempotencyKey);
        if (stored.isPresent()) {
            return replay(idempotencyKey, command, stored.get());
        }

        Order order = orderRepository.save(Order.create(command.userId(), command.productId(), command.quantity()));
        order.markCreated();
        // 동시에 같은 키로 들어온 요청은 여기서 UNIQUE 제약 위반으로 실패하고, 컨트롤러가 재조회해 응답을 재생한다.
        idempotencyStore.save(idempotencyKey, command.fingerprint(), order.getId());
        publishEvents(order);
        return new OrderResult(order, false);
    }

    public OrderResult findPreviousResult(String idempotencyKey, CreateOrderCommand command) {
        var stored = idempotencyStore.find(idempotencyKey)
                .orElseThrow(() -> new IdempotencyInProgressException(idempotencyKey));
        return replay(idempotencyKey, command, stored);
    }

    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    @Transactional
    public Order cancelOrder(Long orderId, String reason) {
        Order order = getOrder(orderId);
        order.cancel(reason);
        publishEvents(order);
        return order;
    }

    private OrderResult replay(String key, CreateOrderCommand command, IdempotencyStore.StoredResult stored) {
        if (!stored.fingerprint().equals(command.fingerprint())) {
            throw new IdempotencyConflictException(key);
        }
        return new OrderResult(getOrder(stored.orderId()), true);
    }

    private void publishEvents(Order order) {
        order.pullDomainEvents().forEach(eventPublisher::publishEvent);
    }
}
