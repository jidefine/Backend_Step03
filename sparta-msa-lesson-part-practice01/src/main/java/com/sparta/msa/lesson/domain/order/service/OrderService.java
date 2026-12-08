package com.sparta.msa.lesson.domain.order.service;

import com.sparta.msa.lesson.domain.order.entity.Order;
import com.sparta.msa.lesson.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrderService {

  private final OrderRepository orderRepository;

  public void getOrder(Long orderId) {
    // 즉시 로딩
    Order order = orderRepository.findById(orderId)
        .orElseThrow(() -> new RuntimeException("주문 없음"));
    //Order order = Order.builder().build(); // OrderRepository.findById(id)로 불러옴

    // 사용 시점. 지연 로딩
    String userName = order.getUser().getName(); // 조인이 걸려서 user 정보를 불러옴

  }

}
