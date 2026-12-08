package com.ecommerce.order.presentation.dto;

import com.ecommerce.order.application.CreateOrderCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(@NotNull Long userId, @NotNull Long productId, @Positive int quantity) {

    public CreateOrderCommand toCommand() {
        return new CreateOrderCommand(userId, productId, quantity);
    }
}
