package com.ecommerce.order.domain.model;

import com.ecommerce.order.domain.event.OrderCancelledEvent;
import com.ecommerce.order.domain.event.OrderCreatedEvent;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 애그리거트 루트: 주문. 상태 변경은 비즈니스 메서드로만 가능하다. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "orders")
public class Order extends AggregateRoot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long productId;
    private int quantity;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private String cancelReason;
    private LocalDateTime createdAt;

    public static Order create(Long userId, Long productId, int quantity) {
        if (userId == null || productId == null) {
            throw new IllegalArgumentException("userId 와 productId 는 필수입니다.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("주문 수량은 1개 이상이어야 합니다.");
        }
        Order order = new Order();
        order.userId = userId;
        order.productId = productId;
        order.quantity = quantity;
        order.status = OrderStatus.PENDING;
        order.createdAt = LocalDateTime.now();
        return order;
    }

    /** 저장으로 ID 가 생긴 뒤 호출해 "주문이 생성됨" 이벤트를 기록한다. */
    public void markCreated() {
        registerEvent(new OrderCreatedEvent(id, userId, productId, quantity, LocalDateTime.now()));
    }

    public void cancel(String reason) {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("PENDING 상태의 주문만 취소할 수 있습니다. status=" + status);
        }
        this.status = OrderStatus.CANCELLED;
        this.cancelReason = reason;
        registerEvent(new OrderCancelledEvent(id, userId, productId, quantity, reason, LocalDateTime.now()));
    }
}
