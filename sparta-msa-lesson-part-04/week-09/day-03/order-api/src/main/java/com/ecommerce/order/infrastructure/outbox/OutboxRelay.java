package com.ecommerce.order.infrastructure.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.RetriableException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Outbox 릴레이(Polling Publisher).
 * 주기적으로 PENDING 이벤트를 읽어 Kafka 로 보내고, 브로커의 ACK 를 받은 뒤에만 PUBLISHED 로 바꾼다.
 *
 * - 전송 성공 후 상태 변경 전에 서버가 죽으면 같은 이벤트가 다시 발행될 수 있다 → At-Least-Once
 *   → 그래서 컨슈머는 반드시 eventId 로 멱등 처리해야 한다.
 * - 앞선 이벤트가 실패하면 그 뒤 이벤트는 보내지 않고 다음 주기에 다시 시도해 순서를 지킨다.
 * - 브로커 장애 같은 일시적 오류는 PENDING 을 유지해 Kafka 가 복구되면 자동으로 발행된다.
 *   (attemptCount, lastError 를 모니터링해 오래 밀린 이벤트에 알림을 거는 것이 좋다)
 * - 인스턴스를 여러 대 띄우면 같은 행을 동시에 보낼 수 있으므로, 운영에서는
 *   SELECT ... FOR UPDATE SKIP LOCKED, ShedLock, 또는 Debezium(CDC) 같은 방식을 함께 사용한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${order.outbox.relay-interval:1000}")
    public void relay() {
        List<OutboxEvent> pending = outboxEventRepository.findTop100ByStatusOrderByIdAsc(OutboxStatus.PENDING);
        for (OutboxEvent event : pending) {
            if (!publish(event)) {
                break;
            }
        }
    }

    private boolean publish(OutboxEvent event) {
        ProducerRecord<String, String> record =
                new ProducerRecord<>(event.getTopic(), event.getAggregateId(), event.getPayload());
        // 컨슈머가 페이로드를 파싱하지 않고도 중복 여부/종류를 알 수 있도록 헤더에도 넣어 둔다.
        record.headers().add("eventId", event.getEventId().getBytes(StandardCharsets.UTF_8));
        record.headers().add("eventType", event.getEventType().getBytes(StandardCharsets.UTF_8));

        try {
            // 브로커 ACK(acks=all)를 받을 때까지 최대 5초 대기. 받은 뒤에만 PUBLISHED 로 바꾼다.
            SendResult<String, String> result = kafkaTemplate.send(record).get(5, TimeUnit.SECONDS);
            transactionTemplate.executeWithoutResult(status -> outboxEventRepository.findById(event.getId())
                    .ifPresent(OutboxEvent::markPublished));
            log.info("Outbox 발행 성공: eventId={}, eventType={}, partition={}, offset={}",
                    event.getEventId(), event.getEventType(),
                    result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            return true;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            boolean retriable = isRetriable(e);
            // get(5초) 대기 초과로 나는 TimeoutException 은 메시지가 null 이므로 예외 이름을 함께 남긴다. (예: "TimeoutException: null")
            String error = e.getClass().getSimpleName() + ": " + e.getMessage();
            transactionTemplate.executeWithoutResult(status -> outboxEventRepository.findById(event.getId())
                    .ifPresent(o -> {
                        if (retriable) {
                            o.markRetry(error);
                        } else {
                            o.markFailed(error);
                        }
                    }));
            log.warn("Outbox 발행 실패({}): eventId={}, error={}",
                    retriable ? "다음 주기에 재시도" : "FAILED 로 격리", event.getEventId(), error);
            // 일시적 오류면 뒤 이벤트를 멈춰 순서를 지키고, 영구 오류로 격리한 이벤트는 건너뛰고 계속 진행한다.
            return !retriable;
        }
    }

    /** 브로커 연결 실패, 타임아웃처럼 시간이 지나면 해결될 수 있는 오류인지 판단한다. */
    private boolean isRetriable(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof RetriableException || t instanceof TimeoutException) {
                return true;
            }
        }
        return e instanceof InterruptedException;
    }
}
