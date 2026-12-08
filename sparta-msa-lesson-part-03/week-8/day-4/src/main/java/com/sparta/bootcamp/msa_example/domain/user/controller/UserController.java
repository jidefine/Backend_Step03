package com.sparta.bootcamp.msa_example.domain.user.controller;

import com.sparta.bootcamp.msa_example.common.annotation.Loggable;
import com.sparta.bootcamp.msa_example.common.response.ApiResponse;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserCreateRequest;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserEmailUpdateRequest;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserResponse;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserSearchResponse;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserUpdateRequest;
import com.sparta.bootcamp.msa_example.domain.user.service.UserService;
import com.sparta.bootcamp.msa_example.global.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

  private final UserService userService;

  @Loggable
  @GetMapping
  public ApiResponse<Page<UserSearchResponse>> findAll() {
    return ApiResponse.success(userService.searchUser());
  }

  @GetMapping("/{userId}")
  public ApiResponse<UserResponse> findById(@PathVariable Long userId) {
    return ApiResponse.success(userService.getUserById(userId));
  }

  @PostMapping
  public ApiResponse<Void> create(@Valid @RequestBody UserCreateRequest request) {
    userService.create(request);
    return ApiResponse.success();
  }

  @PostMapping("/me/email")
  public ApiResponse<Void> updateEmail(@AuthenticationPrincipal LoginUser loginUser,
      @Valid @RequestBody UserEmailUpdateRequest request) {
    userService.updateEmail(loginUser.getId(), request.getEmail());
    return ApiResponse.success();
  }

  @PutMapping("{userId}")
  public ApiResponse<Void> update(@AuthenticationPrincipal LoginUser loginUser,
      @PathVariable Long userId,
      @Valid @RequestBody UserUpdateRequest request) {
    userService.update(loginUser.getId(), userId, request);
    return ApiResponse.success();
  }

  @DeleteMapping("{userId}")
  public ApiResponse<Void> delete(@AuthenticationPrincipal LoginUser loginUser,
      @PathVariable Long userId) {
    userService.delete(loginUser.getId(), userId);
    return ApiResponse.success();
  }

}
