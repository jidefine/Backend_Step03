package com.ecommerce.order.presentation.dto;

import com.ecommerce.order.domain.model.Order;

import java.time.LocalDateTime;

public record OrderResponse(Long id, Long userId, Long productId, int quantity, String status,
                            String cancelReason, LocalDateTime createdAt) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(order.getId(), order.getUserId(), order.getProductId(), order.getQuantity(),
                order.getStatus().name(), order.getCancelReason(), order.getCreatedAt());
    }
}
