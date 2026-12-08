package com.ecommerce.order.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Producer/Consumer 설정은 application.properties 의 spring.kafka.* 로 Spring Boot 자동 설정에 맡긴다.
 * (ProducerFactory 를 직접 Bean 으로 만들면 acks, enable.idempotence 같은 프로퍼티가 무시되므로 주의)
 * 여기서는 이 서비스가 "발행"하는 토픽만 선언한다.
 */
@Configuration
public class KafkaTopicConfig {

    public static final String ORDER_EVENT_TOPIC = "order-event";

    @Bean
    public NewTopic orderEventTopic() {
        return TopicBuilder.name(ORDER_EVENT_TOPIC)
                .partitions(3)
                .replicas(1)
                .config("retention.ms", "604800000") // 7일
                .build();
    }
}
