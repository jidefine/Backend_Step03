package com.sparta.msa.example_part_3.domain.order.service;

import com.sparta.msa.example_part_3.domain.order.entity.Order;
import com.sparta.msa.example_part_3.domain.order.repository.OrderRepository;
import com.sparta.msa.example_part_3.domain.user.entity.User;
import com.sparta.msa.example_part_3.domain.user.repository.UserRepository;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderInfoService {

  private final UserRepository userRepository;
  private final OrderRepository orderRepository;

  @Transactional(propagation = Propagation.SUPPORTS)
  public User getUser(Long userId) {
    return userRepository.findById(userId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));
  }

  @Transactional(propagation = Propagation.SUPPORTS)
  public Order getOrder(Long purchaseId) {
    return orderRepository.findById(purchaseId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER));
  }

}
