package com.sparta.bootcamp.msa_example.domain.order.dto;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderProductRequest {

  Long productId;

  Integer quantity;

}
