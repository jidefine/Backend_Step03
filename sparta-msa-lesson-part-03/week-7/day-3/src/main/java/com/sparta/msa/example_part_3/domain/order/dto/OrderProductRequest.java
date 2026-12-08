package com.sparta.msa.example_part_3.domain.order.dto;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderProductRequest {

  Long productId;

  Integer quantity;

}
