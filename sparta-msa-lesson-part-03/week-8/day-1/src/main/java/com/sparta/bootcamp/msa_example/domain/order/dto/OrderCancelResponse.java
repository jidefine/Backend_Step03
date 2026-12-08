package com.sparta.bootcamp.msa_example.domain.order.dto;

import com.sparta.bootcamp.msa_example.common.enums.OrderStatus;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderCancelResponse {

  private Long orderId;

  private OrderStatus status;

  private LocalDateTime cancelledAt;

  private List<OrderProductResponse> cancelledProducts;

  private String message;

}
