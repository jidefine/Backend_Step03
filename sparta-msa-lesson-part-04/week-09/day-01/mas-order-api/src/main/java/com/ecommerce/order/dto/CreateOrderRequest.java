package com.ecommerce.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(
        @NotNull Long userId,
        @NotNull Long productId,
        @NotNull @Positive Integer quantity
) {
}
