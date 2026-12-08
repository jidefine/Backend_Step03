package com.ecommerce.order.presentation;

import com.ecommerce.order.application.CreateOrderCommand;
import com.ecommerce.order.application.OrderResult;
import com.ecommerce.order.application.OrderService;
import com.ecommerce.order.presentation.dto.CancelOrderRequest;
import com.ecommerce.order.presentation.dto.CreateOrderRequest;
import com.ecommerce.order.presentation.dto.OrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Order API")
public class OrderController {

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String REPLAYED = "Idempotent-Replayed";

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "주문 생성", description = "같은 Idempotency-Key 로 다시 요청하면 새 주문을 만들지 않고 이전 결과를 돌려준다.")
    public ResponseEntity<OrderResponse> createOrder(
            @Parameter(description = "클라이언트가 생성한 고유 키 (예: UUID)")
            @RequestHeader(IDEMPOTENCY_KEY) @Size(min = 8, max = 100) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {

        CreateOrderCommand command = request.toCommand();
        OrderResult result;
        try {
            result = orderService.createOrder(idempotencyKey, command);
        } catch (DataIntegrityViolationException e) {
            // 같은 키의 요청이 "동시에" 들어와 UNIQUE 제약에 걸린 경우 → 먼저 성공한 요청의 결과를 재생한다.
            result = orderService.findPreviousResult(idempotencyKey, command);
        }

        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .header(REPLAYED, String.valueOf(result.replayed()))
                .body(OrderResponse.from(result.order()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "주문 조회")
    public OrderResponse getOrder(@PathVariable Long id) {
        return OrderResponse.from(orderService.getOrder(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "주문 취소", description = "ORDER_CANCELLED 이벤트가 Outbox 를 거쳐 발행된다.")
    public OrderResponse cancelOrder(@PathVariable Long id, @Valid @RequestBody CancelOrderRequest request) {
        return OrderResponse.from(orderService.cancelOrder(id, request.reason()));
    }
}
