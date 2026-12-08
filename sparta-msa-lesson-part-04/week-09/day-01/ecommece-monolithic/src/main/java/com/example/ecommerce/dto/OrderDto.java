package com.example.ecommerce.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class OrderDto {
    @NotNull
    private Long userId;

    private String shippingAddress;

    @Valid
    @NotEmpty
    private List<OrderItemDto> items;
}
