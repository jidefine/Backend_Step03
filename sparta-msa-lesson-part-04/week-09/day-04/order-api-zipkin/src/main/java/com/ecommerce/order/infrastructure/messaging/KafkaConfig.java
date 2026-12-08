package com.ecommerce.order.infrastructure.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Producer/Consumer 는 application.yml 로 자동 설정한다.
 * spring.kafka.template.observation-enabled / spring.kafka.listener.observation-enabled 가 켜져 있어야
 * Kafka 메시지 헤더(traceparent, b3)로 Trace 가 전파된다.
 */
@Configuration
public class KafkaConfig {

    public static final String ORDER_EVENT = "order-event";

    @Bean
    public NewTopic orderEventTopic() {
        return TopicBuilder.name(ORDER_EVENT).partitions(3).replicas(1).build();
    }
}
