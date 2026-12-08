package com.sparta.bootcamp.msa_example.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserRepository;
import com.sparta.bootcamp.msa_example.global.security.LoginUser;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CsrfTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private UserRepository userRepository;

  private LoginUser loginUser;

  @BeforeEach
  void setUp() {
    loginUser = new LoginUser(userRepository.save(User.builder()
        .name("테스트유저")
        .email("csrf-" + UUID.randomUUID() + "@example.com")
        .passwordHash("hashedPassword")
        .build()));
  }

  @Test
  @DisplayName("CSRF 토큰 없이 상태 변경 요청을 보내면 403으로 거부된다")
  void updateEmail_should_return403_when_noCsrfToken() throws Exception {
    mockMvc.perform(post("/api/users/me/email")
            .with(user(loginUser)) // 로그인은 되어 있지만 (세션 쿠키는 있지만)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\": \"attacker@evil.com\"}"))
        .andExpect(status().isForbidden());

    User user = userRepository.findById(loginUser.getId()).orElseThrow();
    assertThat(user.getEmail()).isNotEqualTo("attacker@evil.com");
  }

  @Test
  @DisplayName("CSRF 토큰을 포함하면 정상 처리된다")
  void updateEmail_should_succeed_when_csrfTokenIncluded() throws Exception {
    String newEmail = "new-" + UUID.randomUUID() + "@example.com";

    mockMvc.perform(post("/api/users/me/email")
            .with(user(loginUser))
            .with(csrf()) // 테스트용 유효한 CSRF 토큰 첨부
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\": \"%s\"}".formatted(newEmail)))
        .andExpect(status().isOk());

    User user = userRepository.findById(loginUser.getId()).orElseThrow();
    assertThat(user.getEmail()).isEqualTo(newEmail);
  }
}
