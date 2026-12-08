package com.sparta.bootcamp.msa_example.domain.product.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.bootcamp.msa_example.domain.category.entity.Category;
import com.sparta.bootcamp.msa_example.domain.category.repository.CategoryRepository;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private CategoryRepository categoryRepository;

  @Autowired
  private ProductRepository productRepository;

  private Product testProduct;

  @BeforeEach
  void setUp() {
    Category category = categoryRepository.save(Category.builder()
        .name("테스트카테고리")
        .build());

    testProduct = productRepository.save(Product.builder()
        .category(category)
        .name("삭제테스트상품")
        .description("삭제 테스트용 상품")
        .price(new BigDecimal("5000"))
        .stock(5)
        .build());
  }

  // 시나리오 3.1: 정상적인 상품 삭제 (성공 케이스)
  @Test
  void testDeleteProduct_Success() throws Exception {
    mockMvc.perform(delete("/api/products/{id}", testProduct.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result").value(true));
  }

  // 시나리오 3.2: 존재하지 않는 상품 삭제 (비즈니스 예외 케이스)
  @Test
  void testDeleteProduct_Fail_NotFound() throws Exception {
    // given: 존재하지 않는 상품 ID
    long nonExistentId = testProduct.getId() + 999_999L;

    // when & then
    mockMvc.perform(delete("/api/products/{id}", nonExistentId))
        .andExpect(jsonPath("$.result").value(false))
        .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_PRODUCT"));
  }
}
