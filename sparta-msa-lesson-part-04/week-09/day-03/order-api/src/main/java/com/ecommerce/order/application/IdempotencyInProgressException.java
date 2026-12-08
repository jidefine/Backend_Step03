package com.ecommerce.order.application;

/** 같은 Idempotency-Key 의 요청이 아직 처리 중(커밋 전)인 경우. 클라이언트는 잠시 후 같은 키로 재시도하면 된다. */
public class IdempotencyInProgressException extends RuntimeException {
    public IdempotencyInProgressException(String key) {
        super("같은 Idempotency-Key 의 요청이 처리 중입니다. 잠시 후 다시 시도하세요: " + key);
    }
}
