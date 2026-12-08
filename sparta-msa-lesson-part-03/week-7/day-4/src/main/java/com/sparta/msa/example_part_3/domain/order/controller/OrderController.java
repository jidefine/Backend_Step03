package com.sparta.msa.example_part_3.domain.order.controller;

import com.sparta.msa.example_part_3.domain.order.dto.OrderRequest;
import com.sparta.msa.example_part_3.domain.order.service.OrderService;
import com.sparta.msa.example_part_3.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/purchases")
public class OrderController {

  private final OrderService orderService;

  @PostMapping
  public ApiResponse<Void> save(@Valid @RequestBody OrderRequest request) {
    orderService.order(request);
    return ApiResponse.ok();
  }

  @PostMapping("/outbox")
  public ApiResponse<Void> saveWithOutbox(@Valid @RequestBody OrderRequest request) {
    orderService.placeOrderWithOutbox(request);
    return ApiResponse.ok();
  }

}
