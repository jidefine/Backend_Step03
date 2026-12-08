package com.sparta.msa.example_part_3.outbox;

import com.sparta.msa.example_part_3.domain.order.entity.Order;
import com.sparta.msa.example_part_3.domain.order.repository.OrderRepository;
import com.sparta.msa.example_part_3.domain.outbox.entity.OutboxEvent;
import com.sparta.msa.example_part_3.domain.outbox.repository.OutboxEventRepository;
import com.sparta.msa.example_part_3.domain.outbox.service.OutboxEventPublisher;
import com.sparta.msa.example_part_3.domain.outbox.service.OutboxEventService;
import com.sparta.msa.example_part_3.domain.user.entity.User;
import com.sparta.msa.example_part_3.domain.user.repository.UserRepository;
import com.sparta.msa.example_part_3.global.enums.OrderStatus;
import com.sparta.msa.example_part_3.global.enums.OutboxStatus;
import java.math.BigDecimal;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

// 테스트마다 상품 1번(재고 20) · 회원 1번을 준비한다. 다른 스레드에서도 보이도록 별도 트랜잭션으로 커밋한다.
@Sql(scripts = "/sql/test-fixture.sql", config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
@SpringBootTest
class OutboxEventServiceTest {

  @Autowired
  private OutboxEventService outboxEventService;

  @Autowired
  private OutboxEventRepository outboxEventRepository;

  @Autowired
  private OutboxEventPublisher outboxEventPublisher;

  @Autowired
  private OrderRepository orderRepository;

  @Autowired
  private UserRepository userRepository;

  @Test
  @DisplayName("주문 저장과 결제 요청 기록(outbox_event)은 같은 트랜잭션으로 함께 커밋된다")
  void recordPaymentRequest_savesReadyEvent() {
    // given
    Order order = createOrder(BigDecimal.valueOf(10000));

    // when
    outboxEventService.recordPaymentRequest(order.getId(), order.getTotalPrice());

    // then
    OutboxEvent event = outboxEventRepository.findAll().stream()
        .filter(e -> e.getIdempotencyKey().equals("ORDER-" + order.getId()))
        .findFirst()
        .orElseThrow();

    Assertions.assertThat(event.getStatus()).isEqualTo(OutboxStatus.READY);
    Assertions.assertThat(event.getEventType()).isEqualTo("PAYMENT_REQUEST");
  }

  @Test
  @DisplayName("발행 프로세스는 외부 호출이 실패하면 이벤트를 FAILED로 표시해 재시도 대상으로 남긴다")
  void publishPendingEvents_marksFailedOnError() {
    // given: 결제 API 엔드포인트가 없으므로 PaymentClient 호출은 실패해야 한다
    Order order = createOrder(BigDecimal.valueOf(10000));
    outboxEventService.recordPaymentRequest(order.getId(), order.getTotalPrice());

    // when
    outboxEventPublisher.publishPendingEvents();

    // then
    OutboxEvent event = outboxEventRepository.findAll().stream()
        .filter(e -> e.getIdempotencyKey().equals("ORDER-" + order.getId()))
        .findFirst()
        .orElseThrow();

    Assertions.assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
    Assertions.assertThat(event.getRetryCount()).isEqualTo(1);
  }

  private Order createOrder(BigDecimal totalPrice) {
    User user = userRepository.findById(1L).orElseThrow();

    return orderRepository.save(Order.builder()
        .user(user)
        .totalPrice(totalPrice)
        .status(OrderStatus.PENDING)
        .build());
  }
}
