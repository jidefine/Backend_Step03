package com.sparta.bootcamp.msa_example.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

// spring-security-test의 csrf()는 공유 컨텍스트의 CsrfFilter 저장소를 테스트용으로 바꿔두므로,
// 실제 쿠키 저장소 동작을 확인하는 이 테스트는 새 컨텍스트에서 실행한다
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
class CsrfTokenIssueTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  @DisplayName("CSRF 토큰 발급 API는 토큰과 함께 XSRF-TOKEN 쿠키를 내려준다")
  void csrf_should_issueTokenCookie() throws Exception {
    mockMvc.perform(get("/api/auth/csrf"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message.headerName").value("X-XSRF-TOKEN"))
        .andExpect(cookie().exists("XSRF-TOKEN"));
  }
}
