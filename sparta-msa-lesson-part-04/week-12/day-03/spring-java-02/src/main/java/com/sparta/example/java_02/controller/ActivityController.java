package com.sparta.example.java_02.controller;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자 활동(User Activity) 로그 예제 (4일차 로그 설계).
 * kv("필드", 값) 으로 남긴 값은 메시지 문자열이 아니라 JSON 의 독립된 필드로 기록되어
 * Elasticsearch 에서 그대로 검색·집계할 수 있다.
 */
@Slf4j
@RestController
@RequestMapping("/api/activity")
public class ActivityController {

  public record ActivityRequest(String userId, String sessionId, String eventType,
                                String productId, Integer price) {
  }

  @PostMapping
  public ResponseEntity<Map<String, String>> record(@RequestBody ActivityRequest request) {
    String eventId = UUID.randomUUID().toString();
    log.info("user activity {}",
        kv("event_type", request.eventType()),
        kv("event_id", eventId),
        kv("user_id", request.userId()),
        kv("session_id", request.sessionId()),
        kv("product_id", request.productId()),
        kv("price", request.price()),
        kv("log_type", "user_activity"));
    return ResponseEntity.ok(Map.of("event_id", eventId));
  }
}
