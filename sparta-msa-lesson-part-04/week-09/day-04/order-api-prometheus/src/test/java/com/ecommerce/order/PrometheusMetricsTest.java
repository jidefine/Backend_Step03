package com.ecommerce.order;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Grafana 대시보드가 사용하는 메트릭 이름이 실제로 노출되는지 검증한다. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:orderdb;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
@AutoConfigureObservability
class PrometheusMetricsTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void businessMetricsAreExposed() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"productId\":1,\"quantity\":3}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("order_created_count_total{application=\"order-api\"} 1.0")))
                .andExpect(content().string(containsString("order_create_duration_seconds_bucket")))
                .andExpect(content().string(containsString("order_quantity_sum{application=\"order-api\"} 3.0")))
                .andExpect(content().string(containsString("http_server_requests_seconds_bucket")));
    }
}
