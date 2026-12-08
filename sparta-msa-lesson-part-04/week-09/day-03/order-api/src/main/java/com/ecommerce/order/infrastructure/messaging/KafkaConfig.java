package com.ecommerce.order.infrastructure.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Producer / Consumer 의 기본 설정은 application.yml(spring.kafka.*)로 Spring Boot 에 맡기고,
 * 여기서는 "토픽 설계"와 "실패 처리 전략"만 정의한다.
 */
@Slf4j
@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic orderEventTopic() {
        return TopicBuilder.name(KafkaTopics.ORDER_EVENT)
                .partitions(3)
                .replicas(1)
                .config("retention.ms", "604800000") // 7일 보관 → 그 안에서는 Replay 가능
                .build();
    }

    /** DLT 는 원본과 같은 파티션 번호로 보내지므로 파티션 수를 원본과 맞춘다. */
    @Bean
    public NewTopic orderEventDltTopic() {
        return TopicBuilder.name(KafkaTopics.ORDER_EVENT_DLT)
                .partitions(3)
                .replicas(1)
                .build();
    }

    /**
     * 컨슈머 실패 처리 전략
     *  - 일시적 오류: 1초 간격으로 최대 3번 재시도
     *  - 재시도해도 소용없는 오류(JSON 파싱 실패 등): 재시도 없이 즉시 DLT 로 격리
     *  - 재시도를 모두 소진하면 DLT 로 보내고 오프셋을 커밋해 "독이 든 메시지(Poison Pill)"가 파티션을 막지 않게 한다.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        // 목적지를 명시한다: order-event 의 N번 파티션 메시지 → order-event.DLT 의 N번 파티션
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", record.partition()));
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3));
        errorHandler.addNotRetryableExceptions(JsonProcessingException.class, IllegalArgumentException.class);
        errorHandler.setRetryListeners((record, ex, attempt) ->
                log.warn("메시지 처리 실패 (시도 {}회): topic={}, offset={}, error={}",
                        attempt, record.topic(), record.offset(), ex.getMessage()));
        return errorHandler;
    }
}
