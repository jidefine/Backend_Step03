package com.ecommerce.order;

import com.ecommerce.order.infrastructure.outbox.OutboxEventRepository;
import com.ecommerce.order.infrastructure.outbox.OutboxStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Kafka 가 죽어 있어도 주문은 성공하고, 이벤트는 Outbox 에 PENDING 으로 남아 복구를 기다린다. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:kafkadown;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.kafka.bootstrap-servers=localhost:1",       // 아무도 듣고 있지 않은 포트
        "spring.kafka.producer.properties.max.block.ms=500",
        "spring.kafka.listener.auto-startup=false",
        "order.outbox.relay-interval=200"
})
@AutoConfigureMockMvc
class KafkaDownOutboxTest {

    @Autowired MockMvc mockMvc;
    @Autowired OutboxEventRepository outboxEventRepository;

    @Test
    void orderSucceedsAndEventWaitsInOutbox() throws Exception {
        mockMvc.perform(post("/api/orders").header("Idempotency-Key", "kafka-down-0001")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userId\":3,\"productId\":1,\"quantity\":1}"))
                .andExpect(status().isCreated());

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(outboxEventRepository.findAll()).singleElement().satisfies(e -> {
                    assertThat(e.getStatus()).isEqualTo(OutboxStatus.PENDING);
                    assertThat(e.getAttemptCount()).isGreaterThanOrEqualTo(2);
                    assertThat(e.getLastError()).isNotBlank();
                }));
    }
}
