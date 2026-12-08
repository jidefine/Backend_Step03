package com.ecommerce.order.presentation;

import com.ecommerce.order.infrastructure.outbox.OutboxEvent;
import com.ecommerce.order.infrastructure.outbox.OutboxEventRepository;
import com.ecommerce.order.infrastructure.stats.UserOrderStats;
import com.ecommerce.order.infrastructure.stats.UserOrderStatsRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 실습 관찰용 API: Outbox 상태와 컨슈머가 만든 읽기 모델을 확인한다. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "실습 관찰용 API")
public class MonitoringController {

    private final OutboxEventRepository outboxEventRepository;
    private final UserOrderStatsRepository statsRepository;

    @GetMapping("/outbox")
    @Operation(summary = "최근 Outbox 이벤트 20건")
    public List<OutboxView> recentOutbox() {
        return outboxEventRepository.findTop20ByOrderByIdDesc().stream().map(OutboxView::from).toList();
    }

    @GetMapping("/stats/users/{userId}")
    @Operation(summary = "사용자별 주문 통계 (컨슈머가 만든 읽기 모델)")
    public UserOrderStats userStats(@PathVariable Long userId) {
        return statsRepository.findById(userId).orElseGet(() -> new UserOrderStats(userId));
    }

    public record OutboxView(Long id, String eventId, String eventType, String aggregateId, String status,
                             int attemptCount, String lastError, String createdAt, String publishedAt) {
        static OutboxView from(OutboxEvent e) {
            return new OutboxView(e.getId(), e.getEventId(), e.getEventType(), e.getAggregateId(), e.getStatus().name(),
                    e.getAttemptCount(), e.getLastError(), String.valueOf(e.getCreatedAt()), String.valueOf(e.getPublishedAt()));
        }
    }
}
