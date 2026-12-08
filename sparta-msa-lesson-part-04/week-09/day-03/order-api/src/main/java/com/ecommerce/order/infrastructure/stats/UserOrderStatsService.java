package com.ecommerce.order.infrastructure.stats;

import com.ecommerce.order.infrastructure.messaging.EventEnvelope;
import com.ecommerce.order.infrastructure.messaging.ProcessedEvent;
import com.ecommerce.order.infrastructure.messaging.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserOrderStatsService {

    private final UserOrderStatsRepository statsRepository;
    private final ProcessedEventRepository processedEventRepository;

    @Value("${spring.kafka.consumer.group-id}")
    private String consumerGroup;

    /**
     * 멱등 컨슈머의 핵심: "처리 여부 확인 → 비즈니스 처리 → 처리 기록"을 하나의 트랜잭션으로 묶는다.
     * 중간에 실패하면 전부 롤백되고, 같은 메시지가 다시 오면 처음부터 다시 처리된다.
     *
     * @return 실제로 반영했으면 true, 이미 처리한 이벤트면 false
     */
    @Transactional
    public boolean apply(EventEnvelope event) {
        if (processedEventRepository.existsByEventIdAndConsumerGroup(event.eventId(), consumerGroup)) {
            return false;
        }

        EventEnvelope.OrderPayload payload = event.payload();
        UserOrderStats stats = statsRepository.findById(payload.userId())
                .orElseGet(() -> statsRepository.save(new UserOrderStats(payload.userId())));

        switch (event.eventType()) {
            case "ORDER_CREATED" -> stats.increase(payload.quantity());
            case "ORDER_CANCELLED" -> stats.decrease(payload.quantity());
            default -> throw new IllegalArgumentException("지원하지 않는 이벤트 타입: " + event.eventType());
        }

        // UNIQUE(event_id, consumer_group) 위반 시 예외 → 트랜잭션 롤백 → 재시도 시 위의 exists 검사에서 걸러진다.
        processedEventRepository.saveAndFlush(new ProcessedEvent(event.eventId(), consumerGroup));
        return true;
    }
}
