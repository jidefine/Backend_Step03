package com.ecommerce.order.presentation.dto;

import jakarta.validation.constraints.Min;

public record ChangeQuantityRequest(@Min(1) int quantity) {
}
