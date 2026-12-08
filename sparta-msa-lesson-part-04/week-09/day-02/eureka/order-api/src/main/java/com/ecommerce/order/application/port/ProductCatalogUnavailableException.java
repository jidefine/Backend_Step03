package com.ecommerce.order.application.port;

/** 상품 서비스를 찾을 수 없거나 응답하지 않는 경우 (Eureka 에 인스턴스 없음, 타임아웃 등) */
public class ProductCatalogUnavailableException extends RuntimeException {
    public ProductCatalogUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
