package com.sparta.bootcamp.msa_example.domain.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

  @Autowired
  private MockMvc mockMvc;

  // 시나리오 2.1: 정상적인 회원가입 (성공 케이스)
  @Test
  void testRegister_Success() throws Exception {
    // given: 모든 필수 필드가 올바르게 채워진 요청 Body
    String requestBody = """
        {
          "name": "테스트유저",
          "email": "user-%s@example.com",
          "password": "1234567890"
        }
        """.formatted(UUID.randomUUID());

    // when & then
    mockMvc.perform(post("/api/users")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result").value(true));
  }

  // 시나리오 2.2: 필수 필드 누락 (유효성 검증 실패 케이스)
  @Test
  void testRegister_Fail_MissingEmail() throws Exception {
    // given: email이 누락된 요청 Body
    String requestBody = """
        {
          "name": "테스트유저",
          "email": null,
          "password": "1234567890"
        }
        """;

    // when & then
    mockMvc.perform(post("/api/users")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.errorCode").value("VALIDATE_ERROR"));
  }
}
