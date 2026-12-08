package com.sparta.bootcamp.msa_example.domain.order.service;

import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderCancelRequest;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderCancelResponse;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderProductRequest;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderRequest;
import com.sparta.bootcamp.msa_example.domain.order.entity.Order;
import com.sparta.bootcamp.msa_example.domain.order.entity.OrderProduct;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderProductRepository;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderRepository;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

  private final OrderProcessService orderProcessService;
  private final OrderCancelService orderCancelService;

  private final UserRepository userRepository;
  private final OrderRepository orderRepository;
  private final OrderProductRepository orderProductRepository;
  private final ProductRepository productRepository;

  @Transactional
  public Order order(OrderRequest request) {
    User user = userRepository.findById(request.getUserId())
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_USER));

    return orderProcessService.process(user, request.getProducts());
  }

  @Transactional
  public OrderCancelResponse cancel(OrderCancelRequest request) {
    // user 검증은 Auth 에서 수행 했다고 가정
    return orderCancelService.cancelOrder(request.getOrderId(), request.getUserId());
  }

  @Transactional
  public Order createOrder(OrderRequest request) {
    // 1. 구매 객체 생성
    User user = userRepository.findById(request.getUserId()).orElseThrow();
    Order order = orderRepository.save(Order.builder().user(user).build());

    BigDecimal totalPrice = BigDecimal.ZERO;
    List<OrderProduct> orderProducts = new ArrayList<>();

    // 2. 구매 상품 처리 (재고 확인, 아이템 생성, 가격 계산)
    for (OrderProductRequest itemRequest : request.getProducts()) {
      Product product = productRepository.findById(itemRequest.getProductId()).orElseThrow();

      if (itemRequest.getQuantity() > product.getStock()) {
        throw new ServiceException(ServiceExceptionCode.OUT_OF_STOCK_PRODUCT);
      }

      product.reduceStock(itemRequest.getQuantity());
      OrderProduct orderProduct = OrderProduct.builder()
          .product(product)
          .order(order)
          .quantity(itemRequest.getQuantity())
          .price(product.getPrice())
          .build();

      orderProducts.add(orderProduct);
      totalPrice = totalPrice.add(
          product.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
    }

    // 3. 구매 정보 업데이트 및 저장
    order.setTotalPrice(totalPrice);
    orderProductRepository.saveAll(orderProducts);
    return order;
  }

}