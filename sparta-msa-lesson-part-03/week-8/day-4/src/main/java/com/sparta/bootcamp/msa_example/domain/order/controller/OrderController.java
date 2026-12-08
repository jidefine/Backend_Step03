package com.sparta.bootcamp.msa_example.domain.order.controller;

import com.sparta.bootcamp.msa_example.common.response.ApiResponse;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderRequest;
import com.sparta.bootcamp.msa_example.domain.order.service.OrderService;
import com.sparta.bootcamp.msa_example.global.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

  private final OrderService orderService;

  @PostMapping
  public ApiResponse<Void> save(@AuthenticationPrincipal LoginUser loginUser,
      @Valid @RequestBody OrderRequest request) {
    // 주문자는 요청 Body가 아니라 서버가 인증한 사용자 정보에서 가져온다
    orderService.order(loginUser.getId(), request);
    return ApiResponse.success();
  }

}
