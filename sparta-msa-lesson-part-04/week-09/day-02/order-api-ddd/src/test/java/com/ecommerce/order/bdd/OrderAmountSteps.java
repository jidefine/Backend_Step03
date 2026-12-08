package com.ecommerce.order.bdd;

import com.ecommerce.order.domain.model.DiscountCoupon;
import com.ecommerce.order.domain.model.Money;
import com.ecommerce.order.domain.service.ShippingFeePolicy;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * order_amount.feature 의 Given / When / Then 문장을 자바 메서드에 연결한다.
 * 금액은 기획 문서처럼 "1,000" 형태로 쓰므로 정규식으로 받아 쉼표를 제거한다.
 */
public class OrderAmountSteps {

    private Money cartAmount;
    private Money result;

    @Given("^사용자가 장바구니에 ([\\d,]+)원짜리 상품을 담았을 때$")
    public void 장바구니에_상품을_담는다(String amount) {
        cartAmount = won(amount);
    }

    @When("^구매 페이지에서 '(\\d+)% 할인 쿠폰'을 적용하면$")
    public void 할인_쿠폰을_적용한다(int ratePercent) {
        result = new DiscountCoupon(ratePercent).apply(cartAmount);
    }

    @Then("^최종 결제 금액은 ([\\d,]+)원으로 계산되어야 한다$")
    public void 최종_결제_금액을_확인한다(String expected) {
        assertThat(result).isEqualTo(won(expected));
    }

    @When("^배송비를 계산하면$")
    public void 배송비를_계산한다() {
        result = new ShippingFeePolicy().calculate(cartAmount);
    }

    @Then("^배송비는 ([\\d,]+)원이어야 한다$")
    public void 배송비를_확인한다(String expected) {
        assertThat(result).isEqualTo(won(expected));
    }

    private static Money won(String amount) {
        return Money.won(Long.parseLong(amount.replace(",", "")));
    }
}
