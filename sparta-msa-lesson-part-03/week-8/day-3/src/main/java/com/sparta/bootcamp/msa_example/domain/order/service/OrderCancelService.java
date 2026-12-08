package com.sparta.bootcamp.msa_example.domain.order.service;

import com.sparta.bootcamp.msa_example.common.constant.Constants;
import com.sparta.bootcamp.msa_example.common.enums.OrderStatus;
import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderCancelResponse;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderProductResponse;
import com.sparta.bootcamp.msa_example.domain.order.entity.Order;
import com.sparta.bootcamp.msa_example.domain.order.entity.OrderProduct;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderProductRepository;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderRepository;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderCancelService {

  private final OrderRepository orderRepository;
  private final OrderProductRepository orderProductRepository;
  private final ProductRepository productRepository;

  @Transactional
  public OrderCancelResponse cancelOrder(Long orderId, Long userId) {
    // 1. 주문 정보 조회 및 권한 확인
    Order order = orderRepository.findByIdAndUser_Id(orderId, userId)
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_ORDER));

    // 2. 취소 가능 여부 확인 및 상태 변경
    validateOrderStatus(order);

    // 3. 주문 상품 목록 조회
    List<OrderProduct> orderProducts = orderProductRepository.findByOrder_Id(
        orderId);

    // 4. 재고 복원
    restoreProductStock(orderProducts);

    List<OrderProductResponse> orderProductResponses = getOrderProductResponses(
        orderProducts);

    return OrderCancelResponse.builder()
        .orderId(order.getId())
        .status(order.getStatus())
        .cancelledAt(order.getUpdatedAt())
        .cancelledProducts(orderProductResponses)
        .message(Constants.ORDER_CANCEL_MESSAGE)
        .build();
  }

  private void restoreProductStock(List<OrderProduct> orderProducts) {
    for (OrderProduct orderProduct : orderProducts) {
      Product product = orderProduct.getProduct();

      // 재고 복원 (현재 재고 + 취소된 수량)
      product.increaseStock(orderProduct.getQuantity());

      productRepository.save(product);
    }
  }

  private void validateOrderStatus(Order order) {
    if (order.getStatus() != OrderStatus.PENDING) {
      throw new ServiceException(ServiceExceptionCode.CANNOT_CANCEL);
    }
    order.setStatus(OrderStatus.CANCELED);
  }

  private List<OrderProductResponse> getOrderProductResponses(
      List<OrderProduct> orderProducts) {
    return orderProducts.stream()
        .map((orderProduct) -> {
          Product product = orderProduct.getProduct();
          BigDecimal totalPrice = orderProduct.getPrice()
              .multiply(BigDecimal.valueOf(orderProduct.getQuantity()));

          return OrderProductResponse.builder()
              .productId(product.getId())
              .productName(product.getName())
              .quantity(orderProduct.getQuantity())
              .price(orderProduct.getPrice())
              .totalPrice(totalPrice)
              .build();
        }).toList();
  }
}
