package com.sparta.bootcamp.msa_example.domain.order.service;

import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderCancelRequest;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderCancelResponse;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderRequest;
import com.sparta.bootcamp.msa_example.domain.order.entity.Order;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderRepository;
import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserRepository;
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

  @Transactional
  public Order order(Long loginUserId, OrderRequest request) {
    User user = userRepository.findById(loginUserId)
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_USER));

    return orderProcessService.process(user, request.getProducts());
  }

  @Transactional
  public OrderCancelResponse cancel(OrderCancelRequest request) {
    // user 검증은 Auth 에서 수행 했다고 가정
    return orderCancelService.cancelOrder(request.getOrderId(), request.getUserId());
  }

}