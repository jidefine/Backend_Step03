package com.ecommerce.order.domain.model;

public enum OrderStatus {
    PENDING,    // 주문 접수 (결제/재고 확인 대기)
    COMPLETED,  // 주문 확정
    CANCELLED;  // 주문 취소

    public boolean isModifiable() {
        return this == PENDING;
    }
}
