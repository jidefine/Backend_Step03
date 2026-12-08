package com.ecommerce.order;

import com.ecommerce.order.infrastructure.messaging.KafkaTopics;
import com.ecommerce.order.infrastructure.outbox.OutboxEvent;
import com.ecommerce.order.infrastructure.outbox.OutboxEventRepository;
import com.ecommerce.order.infrastructure.outbox.OutboxStatus;
import com.ecommerce.order.infrastructure.stats.UserOrderStatsRepository;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Docker 없이 내장 Kafka + H2 로 "멱등키 → Outbox → Kafka → 멱등 컨슈머 → DLT" 전체 흐름을 검증한다.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:orderdb;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "order.outbox.relay-interval=200"
})
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 3, topics = {KafkaTopics.ORDER_EVENT, KafkaTopics.ORDER_EVENT_DLT})
class OrderEventFlowTest {

    private static final String BODY = "{\"userId\":7,\"productId\":1,\"quantity\":2}";

    @Autowired MockMvc mockMvc;
    @Autowired OutboxEventRepository outboxEventRepository;
    @Autowired UserOrderStatsRepository statsRepository;
    @Autowired KafkaTemplate<String, String> kafkaTemplate;
    @Autowired EmbeddedKafkaBroker broker;

    @Test
    void idempotentApiOutboxAndIdempotentConsumer() throws Exception {
        // 1) 최초 요청 → 201 Created
        mockMvc.perform(post("/api/orders").header("Idempotency-Key", "order-key-0001")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "false"))
                .andExpect(jsonPath("$.id").value(1));

        // 2) 같은 키로 재시도(네트워크 타임아웃 가정) → 새 주문 없이 이전 결과 재생
        mockMvc.perform(post("/api/orders").header("Idempotency-Key", "order-key-0001")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.id").value(1));

        // 3) 같은 키 + 다른 본문 → 422
        mockMvc.perform(post("/api/orders").header("Idempotency-Key", "order-key-0001")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY.replace("\"quantity\":2", "\"quantity\":5")))
                .andExpect(status().isUnprocessableEntity());

        // 4) 키 누락 → 400
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest());

        // 5) Outbox 릴레이가 발행 → 컨슈머가 통계 반영 (주문은 1건만 생성됐어야 함)
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            assertThat(outboxEventRepository.findAll()).hasSize(1)
                    .allMatch(e -> e.getStatus() == OutboxStatus.PUBLISHED);
            assertThat(statsRepository.findById(7L)).hasValueSatisfying(s -> assertThat(s.getOrderCount()).isEqualTo(1));
        });

        // 6) 같은 이벤트가 중복 전달돼도(At-Least-Once) 통계는 변하지 않아야 한다
        OutboxEvent published = outboxEventRepository.findAll().get(0);
        kafkaTemplate.send(KafkaTopics.ORDER_EVENT, published.getAggregateId(), published.getPayload()).get();
        kafkaTemplate.send(KafkaTopics.ORDER_EVENT, published.getAggregateId(), published.getPayload()).get();

        // 7) 주문 취소 → ORDER_CANCELLED 발행 → 통계 감소
        mockMvc.perform(post("/api/orders/1/cancel").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"단순 변심\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(statsRepository.findById(7L)).hasValueSatisfying(s -> {
                    assertThat(s.getOrderCount()).isZero();
                    assertThat(s.getTotalQuantity()).isZero();
                }));

        mockMvc.perform(get("/api/stats/users/7")).andExpect(jsonPath("$.orderCount").value(0));
    }

    @Test
    void poisonMessageGoesToDeadLetterTopic() throws Exception {
        Map<String, Object> props = KafkaTestUtils.consumerProps("dlt-test", "false", broker);
        props.put("auto.offset.reset", "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(props,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, KafkaTopics.ORDER_EVENT_DLT);

            kafkaTemplate.send(KafkaTopics.ORDER_EVENT, "99", "this-is-not-json").get();

            ConsumerRecord<String, String> dead =
                    KafkaTestUtils.getSingleRecord(consumer, KafkaTopics.ORDER_EVENT_DLT, Duration.ofSeconds(15));
            assertThat(dead.value()).isEqualTo("this-is-not-json");
            assertThat(dead.headers().lastHeader("kafka_dlt-exception-message")).isNotNull();
        }
    }
}
