package com.sparta.bootcamp.msa_example.domain.order.controller;

import com.sparta.bootcamp.msa_example.common.response.ApiResponse;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderRequest;
import com.sparta.bootcamp.msa_example.domain.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
  public ApiResponse<Void> save(@Valid @RequestBody OrderRequest request) {
    orderService.order(request);
    return ApiResponse.success();
  }

}
