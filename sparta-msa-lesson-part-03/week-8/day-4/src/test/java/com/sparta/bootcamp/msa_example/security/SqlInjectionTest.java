package com.sparta.bootcamp.msa_example.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.bootcamp.msa_example.domain.category.entity.Category;
import com.sparta.bootcamp.msa_example.domain.category.repository.CategoryRepository;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SqlInjectionTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private CategoryRepository categoryRepository;

  @Autowired
  private ProductRepository productRepository;

  private String productName;

  @BeforeEach
  void setUp() {
    Category category = categoryRepository.save(Category.builder()
        .name("테스트카테고리")
        .build());

    productName = "노트북-" + UUID.randomUUID();
    productRepository.save(Product.builder()
        .category(category)
        .name(productName)
        .description("검색 테스트용 상품")
        .price(new BigDecimal("1000000"))
        .stock(10)
        .build());
  }

  @Test
  @DisplayName("정확한 상품명으로 검색하면 해당 상품만 조회된다")
  void searchByName_should_returnProduct_when_exactName() throws Exception {
    mockMvc.perform(get("/api/products/search").param("name", productName))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message.length()").value(1))
        .andExpect(jsonPath("$.message[0].name").value(productName));
  }

  @Test
  @DisplayName("상품명에 SQL 구문을 넣어도 전체 상품이 조회되지 않는다")
  void searchByName_should_returnEmpty_when_sqlInjectionInput() throws Exception {
    // Given: 쿼리 조건을 무력화하려는 악의적인 입력
    String maliciousInput = "' OR '1'='1";

    // When & Then: 입력값이 "값"으로만 취급되어 일치하는 상품이 없어야 한다
    mockMvc.perform(get("/api/products/search").param("name", maliciousInput))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").isEmpty());
  }

  @Test
  @DisplayName("UNION 구문으로 다른 테이블을 조회하려는 입력도 값으로만 취급된다")
  void searchByName_should_returnEmpty_when_unionInjectionInput() throws Exception {
    String maliciousInput = "' UNION SELECT id, email, password_hash FROM users -- ";

    mockMvc.perform(get("/api/products/search").param("name", maliciousInput))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").isEmpty());
  }

  @Test
  @DisplayName("허용 목록에 없는 정렬 조건은 INVALID_SORT_PARAMETER로 거부된다")
  void searchAll_should_reject_when_sortIsNotWhitelisted() throws Exception {
    mockMvc.perform(get("/api/products/search").param("sort", "price; SELECT SLEEP(5)"))
        .andExpect(jsonPath("$.result").value(false))
        .andExpect(jsonPath("$.error.errorCode").value("INVALID_SORT_PARAMETER"));
  }

  @Test
  @DisplayName("허용 목록에 있는 정렬 조건은 정상 조회된다")
  void searchAll_should_succeed_when_sortIsWhitelisted() throws Exception {
    mockMvc.perform(get("/api/products/search").param("sort", "price"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result").value(true));
  }
}
