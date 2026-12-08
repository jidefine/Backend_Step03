package com.ecommerce.product.application;

import com.ecommerce.product.domain.Product;
import com.ecommerce.product.domain.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductQueryService {

    private final ProductRepository productRepository;

    /** Zipkin 에서 "느린 서비스"를 찾아보는 실습용 인위적 지연 (기본 0ms) */
    @Value("${product.simulated-latency-ms:0}")
    private long simulatedLatencyMs;

    public Optional<Product> findProduct(Long id) {
        sleepIfConfigured();
        return productRepository.findById(id);
    }

    private void sleepIfConfigured() {
        if (simulatedLatencyMs <= 0) {
            return;
        }
        try {
            Thread.sleep(simulatedLatencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
