package com.ecommerce.order;

import com.ecommerce.order.infrastructure.messaging.KafkaConfig;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP 요청의 traceId 가 Kafka 메시지 헤더(traceparent)를 타고 컨슈머까지 전파되는지 검증한다. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:orderdb;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "management.zipkin.tracing.export.enabled=false"
})
@AutoConfigureMockMvc
@AutoConfigureObservability
@EmbeddedKafka(partitions = 3, topics = KafkaConfig.ORDER_EVENT)
@ExtendWith(OutputCaptureExtension.class)
class TracePropagationTest {

    @Autowired MockMvc mockMvc;
    @Autowired EmbeddedKafkaBroker broker;

    @Test
    void traceIdFlowsFromHttpToKafkaConsumer(CapturedOutput output) throws Exception {
        Map<String, Object> props = KafkaTestUtils.consumerProps("trace-test", "false", broker);
        props.put("auto.offset.reset", "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(props,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, KafkaConfig.ORDER_EVENT);

            mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"userId\":1,\"productId\":1,\"quantity\":10}"))
                    .andExpect(status().isCreated());

            ConsumerRecord<String, String> record =
                    KafkaTestUtils.getSingleRecord(consumer, KafkaConfig.ORDER_EVENT, Duration.ofSeconds(15));
            String traceparent = new String(record.headers().lastHeader("traceparent").value(), StandardCharsets.UTF_8);
            String traceId = traceparent.split("-")[1];   // 00-<traceId>-<spanId>-01

            await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                    assertThat(output.getOut()).containsPattern("\\[" + traceId + "-[0-9a-f]+\\].*주문 이벤트 수신"));
        }
    }
}
