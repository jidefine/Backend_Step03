package com.ecommerce.product.infrastructure;

import com.ecommerce.product.domain.Product;
import com.ecommerce.product.domain.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** 실습용 상품 데이터. 인스턴스마다 같은 데이터를 갖도록 기동 시 적재한다. */
@Component
@RequiredArgsConstructor
public class SampleDataLoader implements ApplicationRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(ApplicationArguments args) {
        productRepository.save(new Product(1L, "커피 쿠폰", BigDecimal.valueOf(5_000)));
        productRepository.save(new Product(2L, "텀블러", BigDecimal.valueOf(25_000)));
        productRepository.save(new Product(3L, "원두 1kg", BigDecimal.valueOf(18_000)));
    }
}
