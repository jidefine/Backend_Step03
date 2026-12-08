package com.ecommerce.order.infrastructure.stats;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 이벤트를 소비해 만드는 읽기 모델(Read Model): 사용자별 주문 건수 / 수량 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "user_order_stats")
public class UserOrderStats {

    @Id
    private Long userId;
    private long orderCount;
    private long totalQuantity;

    public UserOrderStats(Long userId) {
        this.userId = userId;
    }

    public void increase(int quantity) {
        orderCount++;
        totalQuantity += quantity;
    }

    public void decrease(int quantity) {
        orderCount--;
        totalQuantity -= quantity;
    }
}
