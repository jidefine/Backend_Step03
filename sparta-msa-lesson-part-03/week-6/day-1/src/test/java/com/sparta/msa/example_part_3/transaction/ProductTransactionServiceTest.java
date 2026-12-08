package com.sparta.msa.example_part_3.transaction;

import com.sparta.msa.example_part_3.domain.product.entity.Product;
import com.sparta.msa.example_part_3.domain.product.repository.ProductRepository;
import com.sparta.msa.example_part_3.domain.product.service.ProductTransactionService;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

// 테스트마다 상품 1번(재고 20) · 회원 1번을 준비한다. 다른 스레드에서도 보이도록 별도 트랜잭션으로 커밋한다.
@Sql(scripts = "/sql/test-fixture.sql", config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
@SpringBootTest
class ProductTransactionServiceTest {

  @Autowired
  private ProductTransactionService productTransactionService;

  @Autowired
  private ProductRepository productRepository;

  @Test
  void testUpdateProductStockSuccess() {
    // given
    Long productId = 1L;
    Product product = productRepository.findById(productId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    // when
    productTransactionService.updateProductStock(product.getId(), 3);

    // then
    Product resultProduct = productRepository.findById(productId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    Assertions.assertEquals(product.getStock(), resultProduct.getStock() + 3);
  }

  @Test
  void testUpdateProductStockSuccessTransactional() {
    // given
    Long productId = 1L;
    Product product = productTransactionService.getProduct(productId);

    // when
    productTransactionService.updateProductStockTransactional(product.getId(), 3);

    // then
    Product resultProduct = productRepository.findById(productId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    Assertions.assertEquals(product.getStock(), resultProduct.getStock() + 3);
  }
}
