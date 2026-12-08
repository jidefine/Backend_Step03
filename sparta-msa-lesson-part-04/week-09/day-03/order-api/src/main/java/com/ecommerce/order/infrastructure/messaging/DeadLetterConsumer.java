package com.ecommerce.order.infrastructure.messaging;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/** DLT 에 격리된 메시지를 확인하는 용도. 실무에서는 알림을 보내고, 원인 수정 후 원본 토픽으로 재발행한다. */
@Slf4j
@Component
public class DeadLetterConsumer {

    @KafkaListener(topics = KafkaTopics.ORDER_EVENT_DLT, groupId = "${spring.kafka.consumer.group-id}-dlt")
    public void consume(ConsumerRecord<String, String> record,
                        @Header(name = KafkaHeaders.DLT_EXCEPTION_MESSAGE, required = false) String error,
                        Acknowledgment ack) {
        log.error("DLT 메시지 격리됨: key={}, error={}, payload={}", record.key(), error, record.value());
        ack.acknowledge();
    }
}
