package com.sparta.bootcamp.msa_example.domain.order.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.bootcamp.msa_example.domain.category.entity.Category;
import com.sparta.bootcamp.msa_example.domain.category.repository.CategoryRepository;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserRepository;
import com.sparta.bootcamp.msa_example.global.security.LoginUser;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {

  @Autowired
  private MockMvc mockMvc; // API 테스트를 위한 핵심 객체

  @Autowired
  private CategoryRepository categoryRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private ProductRepository productRepository;

  private LoginUser loginUser;
  private Product testProduct;

  @BeforeEach
  void setUp() {
    Category category = categoryRepository.save(Category.builder()
        .name("테스트카테고리")
        .build());

    User testUser = userRepository.save(User.builder()
        .name("테스트유저")
        .email("order-test-" + UUID.randomUUID() + "@example.com")
        .passwordHash("hashedPassword")
        .build());
    loginUser = new LoginUser(testUser);

    testProduct = productRepository.save(Product.builder()
        .category(category)
        .name("테스트상품")
        .description("주문 테스트용 상품")
        .price(new BigDecimal("10000"))
        .stock(10)
        .build());
  }

  // 주문 생성 성공 테스트: 주문자는 요청 Body가 아니라 로그인한 사용자 정보로 결정된다
  @Test
  void testCreateOrder_Success() throws Exception {
    // given: 테스트에 사용할 요청 Body 준비 (userId 없음)
    String requestBody = """
        {
          "products": [
            { "productId": %d, "quantity": 2 }
          ]
        }
        """.formatted(testProduct.getId());

    // when & then: 로그인한 사용자로, CSRF 토큰을 포함해 API를 호출하고 응답을 검증
    mockMvc.perform(post("/api/orders")
            .with(user(loginUser))                     // 1. 로그인한 사용자로 요청
            .with(csrf())                              // 2. 유효한 CSRF 토큰 첨부
            .contentType(MediaType.APPLICATION_JSON)   // 3. 요청의 Content-Type을 JSON으로 설정
            .content(requestBody)                      // 4. 요청 Body에 JSON 데이터 추가
            .accept(MediaType.APPLICATION_JSON))       // 5. 클라이언트가 JSON 응답을 기대함을 명시
        .andExpect(status().isOk())                    // 6. 응답 상태 코드가 200 OK 인지 검증
        .andExpect(jsonPath("$.result").value(true));  // 7. 응답 Body의 result 필드가 true인지 검증
  }

  // 시나리오 1: 유효성 검증(Validation) 실패 테스트
  @Test
  void testCreateOrder_Fail_MissingProducts() throws Exception {
    // given: 주문 상품 목록이 null인 요청 Body
    String requestBody = """
        {
          "products": null
        }
        """;

    // when & then
    mockMvc.perform(post("/api/orders")
            .with(user(loginUser))
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.errorCode").value("VALIDATE_ERROR"));
  }

  // 시나리오 2: 비즈니스 로직 실패 테스트
  @Test
  void testCreateOrder_Fail_InsufficientStock() throws Exception {
    // given: 재고(10개)보다 많은 수량(1000개)을 주문하는 요청 Body
    String requestBody = """
        {
          "products": [
            { "productId": %d, "quantity": 1000 }
          ]
        }
        """.formatted(testProduct.getId());

    // when & then
    mockMvc.perform(post("/api/orders")
            .with(user(loginUser))
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(jsonPath("$.result").value(false))
        .andExpect(jsonPath("$.error.errorCode").value("OUT_OF_STOCK_PRODUCT"));
  }

  // 시나리오 3: 로그인하지 않은 사용자는 주문할 수 없다
  @Test
  void testCreateOrder_Fail_Unauthenticated() throws Exception {
    String requestBody = """
        {
          "products": [
            { "productId": %d, "quantity": 1 }
          ]
        }
        """.formatted(testProduct.getId());

    mockMvc.perform(post("/api/orders")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isUnauthorized());
  }
}
