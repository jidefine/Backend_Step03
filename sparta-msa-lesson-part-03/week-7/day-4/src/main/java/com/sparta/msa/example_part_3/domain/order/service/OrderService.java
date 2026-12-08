package com.sparta.msa.example_part_3.domain.order.service;


import com.sparta.msa.example_part_3.domain.order.dto.OrderRequest;
import com.sparta.msa.example_part_3.domain.order.entity.Order;
import com.sparta.msa.example_part_3.domain.outbox.service.OutboxEventService;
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
  private final OutboxEventService outboxEventService;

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

  // 주문 저장과 "결제 요청 기록(outbox_event)"을 하나의 트랜잭션으로 묶는다.
  // 결제 API는 이 트랜잭션 밖에서 OutboxEventPublisher가 별도로 호출한다.
  @Transactional
  public Order placeOrderWithOutbox(OrderRequest request) {
    User user = userRepository.findById(request.getUserId())
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

    Order order = orderProcessService.process(user, request.getProducts());

    outboxEventService.recordPaymentRequest(order.getId(), order.getTotalPrice());

    return order;
  }

}