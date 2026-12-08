package com.example.ecommerce.dto;

import com.example.ecommerce.entity.Order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        String shippingAddress,
        BigDecimal totalPrice,
        LocalDateTime orderDate,
        List<Item> items
) {
    public record Item(Long productId, String productName, Integer quantity, BigDecimal price) {
    }

    public static OrderResponse from(Order order) {
        List<Item> items = order.getItems().stream()
                .map(item -> new Item(
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getPrice()))
                .toList();
        return new OrderResponse(order.getId(), order.getUser().getId(), order.getShippingAddress(),
                order.getTotalPrice(), order.getOrderDate(), items);
    }
}
