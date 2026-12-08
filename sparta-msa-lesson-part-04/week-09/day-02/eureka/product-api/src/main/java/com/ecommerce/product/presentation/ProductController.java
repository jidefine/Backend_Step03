package com.ecommerce.product.presentation;

import com.ecommerce.product.application.ProductQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@Slf4j
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductQueryService productQueryService;

    /** 응답에 인스턴스 ID 를 실어 "어느 인스턴스가 처리했는지" 로드밸런싱 결과를 눈으로 확인한다. */
    @Value("${eureka.instance.instance-id}")
    private String instanceId;

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        // 로그의 [traceId-spanId] 가 order-api 로그의 traceId 와 같으면 Trace 가 서비스 경계를 넘어 전파된 것이다.
        log.info("상품 조회 요청: productId={}, instance={}", id, instanceId);
        return productQueryService.findProduct(id)
                .map(p -> ResponseEntity.ok(new ProductResponse(p.getId(), p.getName(), p.getPrice(), instanceId)))
                .orElse(ResponseEntity.notFound().build());
    }

    public record ProductResponse(Long productId, String name, BigDecimal price, String servedBy) {
    }
}
