package com.sparta.bootcamp.msa_example.domain.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.sparta.bootcamp.msa_example.domain.user.dto.UserCreateRequest;
import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

  @InjectMocks
  private UserService userService;

  @Mock
  private UserRepository userRepository;

  @Spy
  private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(); // 실제 BCrypt 사용

  @Test
  @DisplayName("회원가입 시 비밀번호는 평문이 아닌 BCrypt 해시로 저장된다")
  void create_should_saveHashedPassword_when_signUp() {
    // Given
    UserCreateRequest request = new UserCreateRequest();
    ReflectionTestUtils.setField(request, "name", "테스트사용자");
    ReflectionTestUtils.setField(request, "email", "test@example.com");
    ReflectionTestUtils.setField(request, "password", "password123");

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

    // When
    userService.create(request);

    // Then: save()에 전달된 User를 꺼내 저장된 비밀번호 값을 검증
    verify(userRepository).save(userCaptor.capture());
    String savedHash = userCaptor.getValue().getPasswordHash();

    assertThat(savedHash).isNotEqualTo("password123");                     // 평문이 아니어야 함
    assertThat(passwordEncoder.matches("password123", savedHash)).isTrue(); // 원래 비밀번호로 검증 가능해야 함
  }
}
