package com.ecommerce.order.presentation;

import com.ecommerce.order.application.OrderService;
import com.ecommerce.order.presentation.dto.CancelOrderRequest;
import com.ecommerce.order.presentation.dto.ChangeQuantityRequest;
import com.ecommerce.order.presentation.dto.OrderResponse;
import com.ecommerce.order.presentation.dto.PlaceOrderRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** 표현 계층: HTTP 요청을 응용 서비스 호출로 바꾸고, 결과를 응답 DTO 로 변환하는 일만 한다. */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return OrderResponse.from(orderService.placeOrder(request.toCommand()));
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable Long orderId) {
        return OrderResponse.from(orderService.getOrder(orderId));
    }

    @PatchMapping("/{orderId}/shipping-address")
    public OrderResponse changeShippingAddress(@PathVariable Long orderId,
                                               @Valid @RequestBody PlaceOrderRequest.Address request) {
        return OrderResponse.from(orderService.changeShippingAddress(
                orderId, request.zipCode(), request.address1(), request.address2()));
    }

    @PatchMapping("/{orderId}/lines/{productId}")
    public OrderResponse changeQuantity(@PathVariable Long orderId, @PathVariable Long productId,
                                        @Valid @RequestBody ChangeQuantityRequest request) {
        return OrderResponse.from(orderService.changeQuantity(orderId, productId, request.quantity()));
    }

    @PostMapping("/{orderId}/complete")
    public OrderResponse completeOrder(@PathVariable Long orderId) {
        return OrderResponse.from(orderService.completeOrder(orderId));
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancelOrder(@PathVariable Long orderId, @Valid @RequestBody CancelOrderRequest request) {
        return OrderResponse.from(orderService.cancelOrder(orderId, request.reason()));
    }
}
