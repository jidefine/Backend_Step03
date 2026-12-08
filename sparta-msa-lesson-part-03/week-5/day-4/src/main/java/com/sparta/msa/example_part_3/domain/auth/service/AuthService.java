package com.sparta.msa.example_part_3.domain.auth.service;

import com.sparta.msa.example_part_3.domain.auth.dto.request.LoginRequest;
import com.sparta.msa.example_part_3.domain.auth.dto.request.RegisterRequest;
import com.sparta.msa.example_part_3.domain.auth.dto.response.LoginResponse;
import com.sparta.msa.example_part_3.domain.user.entity.User;
import com.sparta.msa.example_part_3.domain.user.repository.UserRepository;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.enums.Role;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import com.sparta.msa.example_part_3.global.security.CustomUserDetails;
import com.sparta.msa.example_part_3.global.security.UserSessionManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final AuthenticationManager authenticationManager;
  private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
  private final SecurityContextRepository securityContextRepository;
  private final UserSessionManager userSessionManager;

  @Transactional
  public void register(RegisterRequest request) {
    saveUser(request, Role.USER);
  }

  @Transactional
  public void registerAdmin(RegisterRequest request) {
    saveUser(request, Role.ADMIN);
  }

  public LoginResponse login(LoginRequest loginRequest, HttpServletRequest request,
      HttpServletResponse response) {
    Authentication authentication = authenticate(loginRequest);

    sessionAuthenticationStrategy.onAuthentication(authentication, request, response);

    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    securityContextRepository.saveContext(context, request, response);

    return LoginResponse.from((CustomUserDetails) authentication.getPrincipal());
  }

  /**
   * 대상 사용자의 세션을 Redis에서 모두 삭제합니다. 어느 서버에서 만든 세션이든 다음 요청부터 인증되지 않습니다.
   */
  @Transactional(readOnly = true)
  public void forceLogout(Long userId) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

    userSessionManager.logoutAll(user.getEmail());
  }

  private void saveUser(RegisterRequest request, Role role) {
    userRepository.save(User.builder()
        .name(request.getName())
        .phone(request.getPhone())
        .email(request.getEmail())
        .password(passwordEncoder.encode(request.getPassword()))
        .gender(request.getGender())
        .role(role)
        .build());
  }

  private Authentication authenticate(LoginRequest loginRequest) {
    try {
      return authenticationManager.authenticate(
          new UsernamePasswordAuthenticationToken(
              loginRequest.getEmail(),
              loginRequest.getPassword()
          )
      );
    } catch (AuthenticationException e) {
      throw new DomainException(DomainExceptionCode.LOGIN_FAILED);
    }
  }

}
