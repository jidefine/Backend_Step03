package com.ecommerce.order;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.registry.otlp.OtlpConfig;
import io.micrometer.registry.otlp.OtlpMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Grafana 대시보드가 사용하는 메트릭이 OTLP Registry 에 기록되는지 검증한다.
 * 실제 Push 는 Collector 가 필요하므로, step 을 길게 잡아 테스트 중에는 전송이 일어나지 않게 하고
 * 컨텍스트 종료 시 flush 실패 로그(Connection refused)는 끈다.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:orderdb;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "management.otlp.metrics.export.step=1h",
        "logging.level.io.micrometer.registry.otlp=OFF"
})
@AutoConfigureMockMvc
@AutoConfigureObservability
class OtlpMetricsTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    MeterRegistry registry;

    @Autowired
    OtlpConfig otlpConfig;

    @Test
    void otlpRegistryIsUsed() {
        assertThat(registry).isInstanceOf(OtlpMeterRegistry.class);
        // base-time-unit: seconds 가 적용되어야 Prometheus 이름이 *_seconds_* 가 된다
        assertThat(otlpConfig.baseTimeUnit()).isEqualTo(TimeUnit.SECONDS);
    }

    @Test
    void businessMetricsAreRecorded() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"productId\":1,\"quantity\":3}"))
                .andExpect(status().isCreated());

        // -> order_created_count_total{application="order-api"}
        assertThat(registry.get("order.created.count").tag("application", "order-api").counter().count())
                .isEqualTo(1.0);

        // -> order_quantity_sum
        assertThat(registry.get("order.quantity").summary().totalAmount()).isEqualTo(3.0);

        // -> order_create_duration_seconds_bucket (histogram=true 이므로 버킷이 있어야 한다)
        Timer timer = registry.get("order.create.duration").timer();
        assertThat(timer.count()).isEqualTo(1);
        assertThat(timer.takeSnapshot().histogramCounts()).isNotEmpty();

        // -> http_server_requests_seconds_bucket
        assertThat(registry.get("http.server.requests").tag("uri", "/api/orders").timer()
                .takeSnapshot().histogramCounts()).isNotEmpty();
    }
}
