package com.sparta.msa.example_part_3.domain.auth.controller;

import com.sparta.msa.example_part_3.domain.auth.dto.request.LoginRequest;
import com.sparta.msa.example_part_3.domain.auth.dto.request.RegisterRequest;
import com.sparta.msa.example_part_3.domain.auth.dto.response.LoginResponse;
import com.sparta.msa.example_part_3.domain.auth.service.AuthService;
import com.sparta.msa.example_part_3.global.response.ApiResponse;
import com.sparta.msa.example_part_3.global.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ApiResponse.ok();
    }

    @PostMapping("/admin/register")
    public ApiResponse<Void> registerAdmin(@Valid @RequestBody RegisterRequest request) {
        authService.registerAdmin(request);
        return ApiResponse.ok();
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest,
                                            HttpServletRequest request, HttpServletResponse response) {
        LoginResponse loginResponse = authService.login(loginRequest, request, response);
        return ApiResponse.ok(loginResponse);
    }

    @GetMapping("/status")
    public ApiResponse<LoginResponse> checkStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ApiResponse.ok(LoginResponse.from(userDetails));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response,
                                    Authentication authentication) {
        logoutHandler.logout(request, response, authentication);
        return ApiResponse.ok();
    }

    @PostMapping("/admin/users/{userId}/logout")
    public ApiResponse<Void> forceLogout(@PathVariable Long userId) {
        authService.forceLogout(userId);
        return ApiResponse.ok();
    }

}
