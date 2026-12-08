package com.ecommerce.order;

import com.ecommerce.order.infrastructure.messaging.KafkaTopics;
import com.ecommerce.order.infrastructure.outbox.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/** 같은 Idempotency-Key 로 "동시에" 10번 요청해도 주문(과 이벤트)은 정확히 1건만 만들어져야 한다. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:concurrentdb;MODE=MySQL;LOCK_TIMEOUT=10000",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}"
})
@EmbeddedKafka(partitions = 3, topics = {KafkaTopics.ORDER_EVENT, KafkaTopics.ORDER_EVENT_DLT})
class ConcurrentIdempotencyTest {

    @Autowired TestRestTemplate rest;
    @Autowired OutboxEventRepository outboxEventRepository;

    @Test
    void sameKeyConcurrently() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Idempotency-Key", "concurrent-key-01");
        HttpEntity<String> request = new HttpEntity<>("{\"userId\":1,\"productId\":1,\"quantity\":1}", headers);

        int threads = 10;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return rest.postForEntity("/api/orders", request, String.class).getStatusCode().value();
            }));
        }
        start.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : results) {
            statuses.add(f.get());
        }
        pool.shutdown();

        assertThat(statuses).containsOnlyOnce(201);
        assertThat(statuses).allMatch(code -> code == 201 || code == 200 || code == 409);
        assertThat(outboxEventRepository.count()).isEqualTo(1);
    }
}
