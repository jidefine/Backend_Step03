package com.sparta.bootcamp.msa_example.common.exception;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public enum ServiceExceptionCode {

  NOT_FOUND_PRODUCT("상품을 찾을 수 없습니다."),
  INSUFFICIENT_STOCK("상품의 재고가 부족합니다."),
  NOT_FOUND_USER("유저를 찾을 수 없습니다."),
  OUT_OF_STOCK_PRODUCT("재고 수량이 없습니다."),
  NOT_FOUND_ORDER("주문 내역을 확인 할 수 없습니다."),
  CANNOT_CANCEL("취소 불가능한 상태입니다."),
  INVALID_SORT_PARAMETER("정렬할 수 없는 항목입니다."),
  FORBIDDEN("접근 권한이 없습니다."),
  LOGIN_FAILED("이메일 또는 비밀번호가 올바르지 않습니다."),

  // ... 다른 예외 코드들
  ;

  final String message;
}
