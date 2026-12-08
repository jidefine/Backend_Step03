package com.ecommerce.order.application;

import com.ecommerce.order.domain.model.Order;

/** replayed=true 이면 새로 만든 주문이 아니라 이전 요청의 결과를 다시 돌려준 것이다. */
public record OrderResult(Order order, boolean replayed) {
}
