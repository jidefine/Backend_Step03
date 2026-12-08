package com.sparta.msa.example_part_3.exception;

import com.sparta.msa.example_part_3.domain.product.entity.Product;
import com.sparta.msa.example_part_3.domain.product.repository.ProductRepository;
import com.sparta.msa.example_part_3.domain.product.service.ProductService;
import com.sparta.msa.example_part_3.global.exception.CustomCheckedException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

// 테스트마다 상품 1번(재고 20) · 회원 1번을 준비한다. 다른 스레드에서도 보이도록 별도 트랜잭션으로 커밋한다.
@Sql(scripts = "/sql/test-fixture.sql", config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
@SpringBootTest
public class ProductExceptionTest {

  private static final Logger log = LoggerFactory.getLogger(ProductExceptionTest.class);

  @Autowired
  private ProductService productService;

  @Autowired
  private ProductRepository productRepository;


  @Test
  @DisplayName("체크 예외 발생 시 rollbackFor 설정으로 트랜잭션이 롤백된다")
  void testRollbackForCheckedException() {
    // given: 초기 데이터 준비
    Long productId = 1L;
    Product originalProduct = productRepository.findById(productId).orElseThrow();
    BigDecimal originalPrice = originalProduct.getPrice();

    // when & then: 음수 가격 업데이트 시도 -> CustomCheckedException 발생을 기대
    Assertions.assertThrows(CustomCheckedException.class, () -> {
      productService.updateProductPrice(productId, new BigDecimal("-1000"));
    });

    // then: 롤백이 정상적으로 수행되어 가격이 원래대로 복구되었는지 확인
    Product productAfterRollback = productRepository.findById(productId).orElseThrow();
    Assertions.assertEquals(originalPrice, productAfterRollback.getPrice());
    log.info("롤백 후 가격: {}, 정상 복구됨.", productAfterRollback.getPrice());
  }
}
