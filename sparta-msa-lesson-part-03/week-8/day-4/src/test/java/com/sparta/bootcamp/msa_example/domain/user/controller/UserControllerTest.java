package com.sparta.bootcamp.msa_example.domain.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserRepository;
import com.sparta.bootcamp.msa_example.global.security.LoginUser;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

  private static final String RAW_PASSWORD = "password1234";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  // 시나리오 2.1: 정상적인 회원가입 (성공 케이스)
  @Test
  void testRegister_Success() throws Exception {
    // given: 모든 필수 필드가 올바르게 채워진 요청 Body
    String requestBody = registerBody("user-" + UUID.randomUUID() + "@example.com", RAW_PASSWORD);

    // when & then
    mockMvc.perform(post("/api/users")
            .with(csrf())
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
          "password": "password1234"
        }
        """;

    // when & then
    mockMvc.perform(post("/api/users")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.errorCode").value("VALIDATE_ERROR"));
  }

  @Test
  @DisplayName("숫자로만 된 비밀번호는 비밀번호 정책 위반으로 거부된다")
  void register_should_reject_when_passwordHasOnlyDigits() throws Exception {
    String requestBody = registerBody("user-" + UUID.randomUUID() + "@example.com", "1234567890");

    mockMvc.perform(post("/api/users")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error.errorCode").value("VALIDATE_ERROR"));
  }

  @Test
  @DisplayName("회원가입 시 비밀번호는 평문이 아닌 BCrypt 해시로 저장된다")
  void register_should_storePasswordAsHash() throws Exception {
    // Given
    String email = "hash-" + UUID.randomUUID() + "@example.com";

    // When
    mockMvc.perform(post("/api/users")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerBody(email, RAW_PASSWORD)))
        .andExpect(status().isOk());

    // Then: 저장된 값은 입력한 비밀번호와 다르지만, matches()로는 일치해야 한다
    User saved = userRepository.findByEmail(email).orElseThrow();
    assertThat(saved.getPasswordHash()).isNotEqualTo(RAW_PASSWORD);
    assertThat(passwordEncoder.matches(RAW_PASSWORD, saved.getPasswordHash())).isTrue();
  }

  @Test
  @DisplayName("올바른 이메일과 비밀번호로 로그인하면 성공한다")
  void login_should_succeed_when_credentialsAreValid() throws Exception {
    String email = saveUser(RAW_PASSWORD).getEmail();

    mockMvc.perform(post("/api/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(loginBody(email, RAW_PASSWORD)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result").value(true));
  }

  @Test
  @DisplayName("비밀번호가 틀리면 가입 여부를 알 수 없는 같은 메시지로 401을 반환한다")
  void login_should_return401_when_passwordIsWrong() throws Exception {
    String email = saveUser(RAW_PASSWORD).getEmail();

    mockMvc.perform(post("/api/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(loginBody(email, "wrongPassword1")))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error.errorCode").value("LOGIN_FAILED"));
  }

  @Test
  @DisplayName("다른 회원을 삭제하려고 하면 FORBIDDEN 예외가 발생한다 (IDOR 방지)")
  void delete_should_beForbidden_when_targetIsAnotherUser() throws Exception {
    // Given: 로그인한 사용자와, 삭제 대상인 다른 사용자
    LoginUser loginUser = new LoginUser(saveUser(RAW_PASSWORD));
    User otherUser = saveUser(RAW_PASSWORD);

    // When & Then
    mockMvc.perform(delete("/api/users/{userId}", otherUser.getId())
            .with(user(loginUser))
            .with(csrf()))
        .andExpect(jsonPath("$.result").value(false))
        .andExpect(jsonPath("$.error.errorCode").value("FORBIDDEN"));

    assertThat(userRepository.findById(otherUser.getId())).isPresent();
  }

  private User saveUser(String rawPassword) {
    return userRepository.save(User.builder()
        .name("테스트유저")
        .email("user-" + UUID.randomUUID() + "@example.com")
        .passwordHash(passwordEncoder.encode(rawPassword))
        .build());
  }

  private String registerBody(String email, String password) {
    return """
        {
          "name": "테스트유저",
          "email": "%s",
          "password": "%s"
        }
        """.formatted(email, password);
  }

  private String loginBody(String email, String password) {
    return """
        {
          "email": "%s",
          "password": "%s"
        }
        """.formatted(email, password);
  }
}
