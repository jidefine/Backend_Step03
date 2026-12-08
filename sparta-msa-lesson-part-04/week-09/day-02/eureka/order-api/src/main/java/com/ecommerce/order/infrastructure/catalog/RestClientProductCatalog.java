package com.ecommerce.order.infrastructure.catalog;

import com.ecommerce.order.application.port.ProductCatalog;
import com.ecommerce.order.application.port.ProductCatalogUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * ProductCatalog 포트의 "원격 호출" 어댑터 (order-api-ddd 의 InMemoryProductCatalog 를 대체).
 * - IP/포트가 아닌 서비스 이름(product-api)으로 호출 → Eureka + LoadBalancer 가 실제 주소를 결정
 * - 상품 서비스의 응답 모델(ProductResponse)을 주문 컨텍스트의 모델(ProductInfo)로 번역 → Anti-Corruption Layer
 * domain / application 코드는 한 줄도 바뀌지 않았다.
 */
@Slf4j
@Component
public class RestClientProductCatalog implements ProductCatalog {

    private final RestClient restClient;

    public RestClientProductCatalog(@LoadBalanced RestClient.Builder builder) {
        this.restClient = builder.baseUrl("http://product-api").build();
    }

    @Override
    public Optional<ProductInfo> findById(Long productId) {
        try {
            ProductResponse response = restClient.get()
                    .uri("/api/products/{id}", productId)
                    .retrieve()
                    .body(ProductResponse.class);
            log.info("product-api 응답: productId={}, servedBy={}", productId, response.servedBy());
            return Optional.of(new ProductInfo(response.productId(), response.name(), response.price()));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException | IllegalStateException e) {
            // IllegalStateException: LoadBalancer 가 사용 가능한 인스턴스를 찾지 못한 경우
            throw new ProductCatalogUnavailableException("상품 서비스를 호출할 수 없습니다: " + e.getMessage(), e);
        }
    }

    /** 상품 서비스의 응답 형태. 주문 컨텍스트 안으로는 들여보내지 않는다. */
    record ProductResponse(Long productId, String name, BigDecimal price, String servedBy) {
    }
}
