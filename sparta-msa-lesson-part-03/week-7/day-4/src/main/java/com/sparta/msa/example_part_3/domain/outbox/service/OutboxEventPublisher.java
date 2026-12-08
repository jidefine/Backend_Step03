package com.sparta.msa.example_part_3.domain.outbox.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.msa.example_part_3.domain.outbox.dto.PaymentRequestPayload;
import com.sparta.msa.example_part_3.domain.outbox.entity.OutboxEvent;
import com.sparta.msa.example_part_3.domain.outbox.repository.OutboxEventRepository;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import com.sparta.msa.example_part_3.global.external.payment.client.PaymentClient;
import com.sparta.msa.example_part_3.global.enums.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// DB 커밋과는 무관하게, 주기적으로 발행 대기 중인 이벤트를 확인하여 처리한다.
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventPublisher {

  private final OutboxEventRepository outboxEventRepository;
  private final PaymentClient paymentClient;
  private final ObjectMapper objectMapper;

  @Scheduled(fixedDelay = 3000)
  @Transactional
  public void publishPendingEvents() {
    List<OutboxEvent> events = outboxEventRepository.findAllByStatus(OutboxStatus.READY);

    for (OutboxEvent event : events) {
      try {
        PaymentRequestPayload payload = toPayload(event.getPayload());

        // idempotencyKey를 함께 전달하여, 재시도로 같은 요청이 두 번 들어와도
        // 외부 시스템이 중복 처리를 막을 수 있도록 한다.
        paymentClient.requestPayment(event.getIdempotencyKey(), payload);
        event.markSent();
      } catch (Exception e) {
        log.warn("결제 요청 발행 실패. idempotencyKey={}, retryCount={}",
            event.getIdempotencyKey(), event.getRetryCount(), e);
        event.markFailed();
      }
    }
  }

  private PaymentRequestPayload toPayload(String payload) {
    try {
      return objectMapper.readValue(payload, PaymentRequestPayload.class);
    } catch (JsonProcessingException e) {
      throw new DomainException(DomainExceptionCode.JSON_PROCESSING_ERROR);
    }
  }
}
