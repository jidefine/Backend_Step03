package com.sparta.bootcamp.msa_example.domain.order.service;

import com.sparta.bootcamp.msa_example.common.enums.OrderStatus;
import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderProductRequest;
import com.sparta.bootcamp.msa_example.domain.order.entity.Order;
import com.sparta.bootcamp.msa_example.domain.order.entity.OrderProduct;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderProductRepository;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderRepository;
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
public class OrderProcessService {

  private final OrderRepository orderRepository;
  private final ProductRepository productRepository;
  private final OrderProductRepository orderProductRepository;
  private final UserRepository userRepository;

  @Transactional
  public Order process(User user, List<OrderProductRequest> orderItems) {
    // 이제 order 메서드는 "무엇을 하는지" 명확히 보여준다.
    Order order = createAndSaveOrder(user);
    List<OrderProduct> orderProducts = createAndProcessOrderProducts(orderItems,
        order);
    BigDecimal totalPrice = calculateTotalPrice(orderProducts);

    order.setTotalPrice(totalPrice);
    return order;
  }

  // 각 메서드는 "어떻게 하는지" 구체적인 책임을 가진다.
  private Order createAndSaveOrder(User user) {
    return orderRepository.save(Order.builder()
        .user(user)
        .totalPrice(BigDecimal.ZERO)
        .status(OrderStatus.PENDING)
        .build());
  }

  private List<OrderProduct> createAndProcessOrderProducts(
      List<OrderProductRequest> itemRequests, Order order) {
    List<OrderProduct> orderProducts = new ArrayList<>();

    for (OrderProductRequest itemRequest : itemRequests) {
      Product product = productRepository.findById(itemRequest.getProductId()).orElseThrow();

      validateStock(product, itemRequest.getQuantity());
      product.reduceStock(itemRequest.getQuantity());

      OrderProduct orderProduct = OrderProduct.builder()
          .product(product)
          .order(order)
          .quantity(itemRequest.getQuantity())
          .price(product.getPrice())
          .build();

      orderProducts.add(orderProduct);
    }

    orderProductRepository.saveAll(orderProducts);
    return orderProducts;
  }

  private void validateStock(Product product, int requestedQuantity) {
    if (requestedQuantity > product.getStock()) {
      throw new ServiceException(ServiceExceptionCode.OUT_OF_STOCK_PRODUCT);
    }
  }

  private BigDecimal calculateTotalPrice(List<OrderProduct> orderProducts) {
    return orderProducts.stream()
        .map(orderProduct -> orderProduct.getPrice()
            .multiply(BigDecimal.valueOf(orderProduct.getQuantity())))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

}
