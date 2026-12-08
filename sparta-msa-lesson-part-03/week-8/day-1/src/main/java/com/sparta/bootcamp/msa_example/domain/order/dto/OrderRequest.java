package com.sparta.bootcamp.msa_example.domain.order.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderRequest {

  @NotNull
  Long userId;

  @NotNull
  List<OrderProductRequest> products;

}
