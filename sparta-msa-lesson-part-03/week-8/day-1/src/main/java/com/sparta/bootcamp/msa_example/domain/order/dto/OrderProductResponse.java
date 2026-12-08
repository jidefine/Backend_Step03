package com.sparta.bootcamp.msa_example.domain.order.dto;

import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderProductResponse {

  private Long productId;

  private String productName;

  private Integer quantity;

  private BigDecimal price;

  private BigDecimal totalPrice;

}
