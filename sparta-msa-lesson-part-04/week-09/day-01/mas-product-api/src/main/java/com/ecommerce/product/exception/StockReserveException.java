package com.ecommerce.product.exception;

/** 재고 예약에 실패한 "비즈니스 실패". 재시도해도 결과가 같으므로 실패 이벤트로 전환한다. */
public class StockReserveException extends RuntimeException {
    public StockReserveException(String message) {
        super(message);
    }
}
