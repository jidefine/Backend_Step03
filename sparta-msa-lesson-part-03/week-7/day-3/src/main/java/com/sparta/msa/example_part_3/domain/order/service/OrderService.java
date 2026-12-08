package com.sparta.msa.example_part_3.domain.order.service;


import com.sparta.msa.example_part_3.domain.order.dto.OrderRequest;
import com.sparta.msa.example_part_3.domain.order.entity.Order;
import com.sparta.msa.example_part_3.domain.task.entity.TaskQueue;
import com.sparta.msa.example_part_3.domain.task.service.TaskQueueService;
import com.sparta.msa.example_part_3.domain.user.entity.User;
import com.sparta.msa.example_part_3.domain.user.repository.UserRepository;
import com.sparta.msa.example_part_3.global.enums.TaskType;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

  private final TaskQueueService taskQueueService;
  private final OrderInfoService orderInfoService;
  private final OrderProcessService orderProcessService;

  private final UserRepository userRepository;

  @Transactional(propagation = Propagation.REQUIRED)
  public void orderRequest(OrderRequest request) {
    User user = orderInfoService.getUser(request.getUserId());

    TaskQueue taskQueue = taskQueueService.requestQueue(TaskType.ORDER);
    orderProcessService.orderProcess(taskQueue.getId(), request, user);
  }

  @Transactional
  public Order order(OrderRequest request) {
    User user = userRepository.findById(request.getUserId())
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

    return orderProcessService.process(user, request.getProducts());
  }

}