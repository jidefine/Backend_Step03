package com.sparta.msa.example_part_3.domain.product.dto.request;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.FieldDefaults;

@ToString
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductDecreaseStockRequest {

  Integer decreaseStock;

}