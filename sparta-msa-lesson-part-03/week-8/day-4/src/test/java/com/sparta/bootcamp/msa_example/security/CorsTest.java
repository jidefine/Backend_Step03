package com.sparta.bootcamp.msa_example.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "cors.allowed-origins=https://shop.com")
@AutoConfigureMockMvc
class CorsTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  @DisplayName("허용되지 않은 출처의 Preflight 요청은 거부된다")
  void preflight_should_beRejected_when_originNotAllowed() throws Exception {
    mockMvc.perform(options("/api/orders")
            .header("Origin", "https://evil.com")
            .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isForbidden())
        .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
  }

  @Test
  @DisplayName("허용된 출처의 Preflight 요청은 해당 출처를 응답 헤더에 담아 허용한다")
  void preflight_should_beAllowed_when_originAllowed() throws Exception {
    mockMvc.perform(options("/api/orders")
            .header("Origin", "https://shop.com")
            .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "https://shop.com"))
        .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
  }
}
