package com.ecommerce.order.application;

public record CreateOrderCommand(Long userId, Long productId, int quantity) {

    /** 멱등키 검증에 사용할 요청 지문(fingerprint). 같은 키로 "다른 내용"을 보내는 실수를 잡아낸다. */
    public String fingerprint() {
        return userId + ":" + productId + ":" + quantity;
    }
}
