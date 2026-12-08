Feature: 주문 금액 계산
  기획자, 개발자, QA 가 함께 쓰는 "기획서 겸 테스트 시나리오".
  각 문장은 com.ecommerce.order.bdd.OrderAmountSteps 의 메서드에 연결되어 그대로 실행된다.

  Scenario: 할인 쿠폰 적용
    Given 사용자가 장바구니에 1,000원짜리 상품을 담았을 때
    When 구매 페이지에서 '30% 할인 쿠폰'을 적용하면
    Then 최종 결제 금액은 700원으로 계산되어야 한다

  Scenario Outline: 상품 금액 30,000원 이상 무료 배송
    Given 사용자가 장바구니에 <상품금액>원짜리 상품을 담았을 때
    When 배송비를 계산하면
    Then 배송비는 <배송비>원이어야 한다

    Examples:
      | 상품금액   | 배송비 |
      | 29,999 | 3,000 |
      | 30,000 | 0     |
