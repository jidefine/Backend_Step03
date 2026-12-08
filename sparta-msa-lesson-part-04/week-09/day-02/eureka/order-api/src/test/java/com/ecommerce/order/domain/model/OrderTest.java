package com.ecommerce.order.domain.model;

import com.ecommerce.order.domain.event.OrderCancelledEvent;
import com.ecommerce.order.domain.model.Order.OrderLineSpec;
import com.ecommerce.order.domain.service.ShippingFeePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 도메인 모델은 Spring, DB 없이 순수 자바 단위 테스트로 규칙을 검증할 수 있다.
 * (DDD 로 구조를 잡으면 TDD 가 쉬워지는 이유)
 */
class OrderTest {

    private final ShippingAddress address = new ShippingAddress("06236", "서울시 강남구 테헤란로 1", "10층");

    @Test
    @DisplayName("총 금액은 상품 금액 합계 + 배송비 이다")
    void totalAmount() {
        Order order = Order.place(1L, List.of(
                new OrderLineSpec(1L, "커피 쿠폰", Money.won(5_000), 2),
                new OrderLineSpec(3L, "원두 1kg", Money.won(18_000), 1)
        ), address, Money.won(3_000));

        assertThat(order.linesAmount()).isEqualTo(Money.won(28_000));
        assertThat(order.getTotalAmount()).isEqualTo(Money.won(31_000));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("주문 상품이 없으면 주문을 만들 수 없다")
    void emptyLines() {
        assertThatThrownBy(() -> Order.place(1L, List.of(), address, Money.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("주문 수량은 1개 이상이어야 한다")
    void invalidQuantity() {
        assertThatThrownBy(() -> Order.place(1L,
                List.of(new OrderLineSpec(1L, "커피 쿠폰", Money.won(5_000), 0)), address, Money.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("취소하면 CANCELLED 가 되고 취소 이벤트가 기록된다")
    void cancel() {
        Order order = Order.place(1L, List.of(new OrderLineSpec(1L, "커피 쿠폰", Money.won(5_000), 1)), address, Money.ZERO);

        order.cancel("단순 변심");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.pullDomainEvents()).hasSize(1).first().isInstanceOf(OrderCancelledEvent.class);
    }

    @Test
    @DisplayName("확정된 주문은 취소하거나 배송지를 바꿀 수 없다")
    void cannotModifyCompletedOrder() {
        Order order = Order.place(1L, List.of(new OrderLineSpec(1L, "커피 쿠폰", Money.won(5_000), 1)), address, Money.ZERO);
        order.complete();

        assertThatThrownBy(() -> order.cancel("변심")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> order.changeShippingAddress(address)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("수량을 바꾸면 루트가 배송비와 총액을 다시 계산한다")
    void changeQuantity() {
        ShippingFeePolicy policy = new ShippingFeePolicy();
        Order order = Order.place(1L, List.of(new OrderLineSpec(1L, "커피 쿠폰", Money.won(5_000), 2)),
                address, policy.calculate(Money.won(10_000)));
        assertThat(order.getTotalAmount()).isEqualTo(Money.won(13_000));

        order.changeQuantity(1L, 6, policy);

        assertThat(order.linesAmount()).isEqualTo(Money.won(30_000));
        assertThat(order.getShippingFee()).isEqualTo(Money.ZERO);
        assertThat(order.getTotalAmount()).isEqualTo(Money.won(30_000));
    }

    @Test
    @DisplayName("주문에 없는 상품이나 0개로는 수량을 바꿀 수 없고, 확정된 주문은 수량을 바꿀 수 없다")
    void cannotChangeQuantity() {
        ShippingFeePolicy policy = new ShippingFeePolicy();
        Order order = Order.place(1L, List.of(new OrderLineSpec(1L, "커피 쿠폰", Money.won(5_000), 1)), address, Money.won(3_000));

        assertThatThrownBy(() -> order.changeQuantity(999L, 1, policy)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> order.changeQuantity(1L, 0, policy)).isInstanceOf(IllegalArgumentException.class);

        order.complete();
        assertThatThrownBy(() -> order.changeQuantity(1L, 2, policy)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Money 는 값이 같으면 같은 객체로 취급하고, 음수는 허용하지 않는다")
    void moneyIsValueObject() {
        assertThat(Money.won(1_000).plus(Money.won(2_000))).isEqualTo(Money.won(3_000));
        assertThatThrownBy(() -> Money.won(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("상품 금액이 30,000원 이상이면 배송비가 무료다")
    void shippingFeePolicy() {
        ShippingFeePolicy policy = new ShippingFeePolicy();

        assertThat(policy.calculate(Money.won(29_999))).isEqualTo(Money.won(3_000));
        assertThat(policy.calculate(Money.won(30_000))).isEqualTo(Money.ZERO);
    }
}
