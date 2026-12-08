package com.sparta.msa.example_part_3.domain.order.service;


import com.sparta.msa.example_part_3.domain.order.dto.OrderProductRequest;
import com.sparta.msa.example_part_3.domain.order.dto.OrderRequest;
import com.sparta.msa.example_part_3.domain.order.entity.Order;
import com.sparta.msa.example_part_3.domain.order.entity.OrderProduct;
import com.sparta.msa.example_part_3.domain.order.repository.OrderProductRepository;
import com.sparta.msa.example_part_3.domain.order.repository.OrderRepository;
import com.sparta.msa.example_part_3.domain.product.entity.Product;
import com.sparta.msa.example_part_3.domain.product.repository.ProductRepository;
import com.sparta.msa.example_part_3.domain.task.service.TaskQueueService;
import com.sparta.msa.example_part_3.domain.user.entity.User;
import com.sparta.msa.example_part_3.global.enums.OrderStatus;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderProcessService {

  private final TaskQueueService taskQueueService;
  private final OrderRepository orderRepository;
  private final ProductRepository productRepository;
  private final OrderProductRepository orderProductRepository;

  @Async
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void orderProcess(Long taskQueueId, OrderRequest request, User user) {
    taskQueueService.processQueueById(taskQueueId, (taskQueue) -> {
      Order order = createAndSaveOrder(user);

      taskQueue.setEventId(order.getId());

      List<OrderProduct> orderProducts = createAndProcessOrderProducts(
          request.getProducts(),
          order);

      BigDecimal totalPrice = calculateTotalPrice(orderProducts);
      order.setTotalPrice(totalPrice);
    });
  }

  @Transactional
  public Order process(User user, List<OrderProductRequest> orderItems) {
    Order order = createAndSaveOrder(user);

    List<OrderProduct> orderProducts = createAndProcessOrderProducts(orderItems,
        order);
    BigDecimal totalPrice = calculateTotalPrice(orderProducts);

    order.setTotalPrice(totalPrice);
    return order;
  }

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
      throw new DomainException(DomainExceptionCode.OUT_OF_STOCK_PRODUCT);
    }
  }

  private BigDecimal calculateTotalPrice(List<OrderProduct> orderProducts) {
    return orderProducts.stream()
        .map(orderProduct -> orderProduct.getPrice()
            .multiply(BigDecimal.valueOf(orderProduct.getQuantity())))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

}
