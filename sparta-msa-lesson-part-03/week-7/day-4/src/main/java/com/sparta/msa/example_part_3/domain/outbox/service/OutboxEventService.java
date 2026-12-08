package com.sparta.msa.example_part_3.domain.outbox.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.msa.example_part_3.domain.outbox.dto.PaymentRequestPayload;
import com.sparta.msa.example_part_3.domain.outbox.entity.OutboxEvent;
import com.sparta.msa.example_part_3.domain.outbox.repository.OutboxEventRepository;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OutboxEventService {

  private static final String PAYMENT_REQUEST_EVENT_TYPE = "PAYMENT_REQUEST";

  private final OutboxEventRepository outboxEventRepository;
  private final ObjectMapper objectMapper;

  // 주문을 저장하는 트랜잭션 안에서 함께 호출되어, 같은 트랜잭션으로 커밋/롤백된다.
  // 결제 API는 이 메서드 안에서 직접 호출하지 않는다.
  @Transactional
  public void recordPaymentRequest(Long orderId, BigDecimal totalPrice) {
    PaymentRequestPayload payload = new PaymentRequestPayload(orderId, totalPrice);

    OutboxEvent event = OutboxEvent.builder()
        .idempotencyKey("ORDER-" + orderId) // 주문 1건당 결제 요청은 1개로 고정
        .eventType(PAYMENT_REQUEST_EVENT_TYPE)
        .payload(toJson(payload))
        .build();

    outboxEventRepository.save(event);
  }

  private String toJson(PaymentRequestPayload payload) {
    try {
      return objectMapper.writeValueAsString(payload);
    } catch (JsonProcessingException e) {
      throw new DomainException(DomainExceptionCode.JSON_PROCESSING_ERROR);
    }
  }
}
