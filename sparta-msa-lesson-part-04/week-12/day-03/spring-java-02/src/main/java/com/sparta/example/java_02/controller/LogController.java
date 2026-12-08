package com.sparta.example.java_02.controller;

import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/logs-test")
public class LogController {

  @GetMapping
  public Map<String, String> home() {
    log.info("Home endpoint was accessed");                  // 정상 흐름은 INFO
    return Map.of("message", "Welcome to Spring Boot logging with ELK Stack");
  }

  @GetMapping("/users/{userId}")
  public Map<String, Object> getUser(@PathVariable int userId) {
    log.info("User {} accessed their profile", userId);
    return Map.of("user_id", userId, "status", "success");
  }

  @GetMapping("/warn")
  public Map<String, String> warn() {
    log.warn("Slow response detected");                      // 지금은 처리됐지만 주의가 필요한 상황
    return Map.of("message", "Warning logged");
  }

  @GetMapping("/error")
  public Map<String, String> error() {
    try {
      int result = 1 / 0;
    } catch (ArithmeticException e) {
      log.error("ArithmeticException occurred", e);          // 예외 객체를 마지막 인자로 넘겨 stack_trace 기록
    }
    return Map.of("message", "Error logged");
  }
}
