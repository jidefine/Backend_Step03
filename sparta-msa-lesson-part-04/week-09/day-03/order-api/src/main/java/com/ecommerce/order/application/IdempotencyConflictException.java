package com.ecommerce.order.application;

/** 같은 Idempotency-Key 로 다른 내용의 요청이 들어온 경우 */
public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String key) {
        super("이미 다른 요청에 사용된 Idempotency-Key 입니다: " + key);
    }
}
