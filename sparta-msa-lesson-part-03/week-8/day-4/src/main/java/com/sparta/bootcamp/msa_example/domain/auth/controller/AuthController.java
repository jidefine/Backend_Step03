package com.sparta.bootcamp.msa_example.domain.auth.controller;

import com.sparta.bootcamp.msa_example.common.response.ApiResponse;
import com.sparta.bootcamp.msa_example.domain.auth.dto.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

  private final AuthenticationManager authenticationManager;
  private final SecurityContextRepository securityContextRepository;

  @GetMapping("/csrf")
  public ApiResponse<Map<String, String>> csrf(CsrfToken csrfToken) {
    return ApiResponse.success(Map.of(
        "headerName", csrfToken.getHeaderName(),
        "token", csrfToken.getToken()));
  }

  @PostMapping("/login")
  public ApiResponse<Void> login(@Valid @RequestBody LoginRequest request,
      HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
    Authentication authentication = authenticationManager.authenticate(
        UsernamePasswordAuthenticationToken.unauthenticated(request.getEmail(),
            request.getPassword()));

    // 로그인 전 세션 ID를 그대로 쓰면 세션 고정(Session Fixation) 공격에 노출되므로 새 ID를 발급한다
    if (httpRequest.getSession(false) != null) {
      httpRequest.changeSessionId();
    }

    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    securityContextRepository.saveContext(context, httpRequest, httpResponse);

    return ApiResponse.success();
  }

}
