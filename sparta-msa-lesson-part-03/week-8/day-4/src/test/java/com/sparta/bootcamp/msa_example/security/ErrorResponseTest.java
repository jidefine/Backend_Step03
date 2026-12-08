package com.sparta.bootcamp.msa_example.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.bootcamp.msa_example.domain.product.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ErrorResponseTest {

  private static final String INTERNAL_MESSAGE = "SELECT * FROM users WHERE email = 'admin@sparta.com'";

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private ProductService productService;

  @Test
  @DisplayName("예상하지 못한 예외가 발생해도 응답에는 내부 정보 없이 일반 메시지만 반환된다")
  void serverError_should_notExposeInternalMessage(CapturedOutput output) throws Exception {
    // Given: 내부 정보(SQL)가 담긴 예외를 던지도록 Service를 Mock으로 설정
    when(productService.search(any(), any())).thenThrow(new RuntimeException(INTERNAL_MESSAGE));

    // When & Then: 응답 Body에는 SQL과 예외 클래스명이 없어야 한다
    mockMvc.perform(get("/api/products/search").param("name", "노트북"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.error.errorCode").value("SERVER_ERROR"))
        .andExpect(jsonPath("$.error.errorMessage").value("일시적인 오류가 발생했습니다. 잠시 후 다시 시도해주세요."))
        .andExpect(content().string(not(containsString("SELECT"))))
        .andExpect(content().string(not(containsString("RuntimeException"))));

    // 상세 내용은 서버 로그에만 남아야 한다
    assertThat(output.getOut()).contains(INTERNAL_MESSAGE);
  }
}
