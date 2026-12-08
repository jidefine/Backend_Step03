package com.ecommerce.product.infrastructure;

import com.ecommerce.product.domain.Product;
import com.ecommerce.product.domain.ProductRepository;
import org.springframework.data.jpa.repository.JpaRepository;

/** 이 예제는 작으므로 Spring Data 인터페이스가 도메인 리포지토리를 바로 구현한다. */
public interface ProductJpaRepository extends JpaRepository<Product, Long>, ProductRepository {
}
