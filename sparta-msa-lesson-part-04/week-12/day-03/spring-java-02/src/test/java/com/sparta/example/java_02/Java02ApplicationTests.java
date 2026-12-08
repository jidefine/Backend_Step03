package com.sparta.example.java_02;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** 로그 파일에 Logstash 가 읽을 수 있는 JSON 이 MDC·구조화 필드와 함께 기록되는지 확인한다. */
@SpringBootTest
@AutoConfigureMockMvc
class Java02ApplicationTests {

  @Autowired
  MockMvc mockMvc;

  @Test
  void writesStructuredJsonLog() throws Exception {
    mockMvc.perform(get("/api/logs-test/users/7").header("X-Request-Id", "test-request-1"))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Request-Id", "test-request-1"));

    mockMvc.perform(post("/api/activity").contentType(MediaType.APPLICATION_JSON)
            .content("{\"userId\":\"user_001\",\"sessionId\":\"s1\",\"eventType\":\"add_to_cart\",\"productId\":\"1001\",\"price\":35000}"))
        .andExpect(status().isOk());

    List<String> lines = Files.readAllLines(Path.of("logs/application.log"));
    assertThat(lines).anySatisfy(line -> assertThat(line)
        .contains("\"message\":\"User 7 accessed their profile\"")
        .contains("\"level\":\"INFO\"")
        .contains("\"request_id\":\"test-request-1\"")
        .contains("\"application\":\"java-02\""));
    assertThat(lines).anySatisfy(line -> assertThat(line)
        .contains("\"event_type\":\"add_to_cart\"")
        .contains("\"price\":35000")
        .contains("\"log_type\":\"user_activity\""));
  }
}
