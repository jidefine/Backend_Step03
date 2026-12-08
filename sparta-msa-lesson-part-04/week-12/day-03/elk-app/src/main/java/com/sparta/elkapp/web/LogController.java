package com.sparta.elkapp.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/logs-test")
public class LogController {

    private static final Logger log = LoggerFactory.getLogger(LogController.class);

    @GetMapping
    public ResponseEntity<Map<String, Object>> home() {
        log.info("Home endpoint was accessed");

        return ResponseEntity.ok(Map.of(
                "message", "Welcome to Spring Boot 4.0.6 logging with ELK Stack",
                "timestamp", OffsetDateTime.now().toString()
        ));
    }

    @GetMapping("/error")
    public ResponseEntity<Map<String, Object>> error() {
        try {
            int result = 1 / 0;
            return ResponseEntity.ok(Map.of("result", result));
        } catch (Exception e) {
            log.error("ArithmeticException occurred", e);
        }

        return ResponseEntity.ok(Map.of(
                "message", "Error logged",
                "timestamp", OffsetDateTime.now().toString()
        ));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<Map<String, Object>> getUser(@PathVariable long userId) {
        log.info("User {} accessed their profile", userId);

        return ResponseEntity.ok(Map.of(
                "userId", userId,
                "status", "success",
                "timestamp", OffsetDateTime.now().toString()
        ));
    }
}