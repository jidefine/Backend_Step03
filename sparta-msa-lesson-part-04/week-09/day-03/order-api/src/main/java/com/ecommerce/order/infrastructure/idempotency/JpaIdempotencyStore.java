package com.ecommerce.order.infrastructure.idempotency;

import com.ecommerce.order.application.IdempotencyStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class JpaIdempotencyStore implements IdempotencyStore {

    private final IdempotencyRecordRepository repository;

    @Value("${order.idempotency.ttl:24h}")
    private Duration ttl;

    @Override
    public Optional<StoredResult> find(String key) {
        return repository.findByIdempotencyKey(key)
                .map(r -> new StoredResult(r.getRequestFingerprint(), r.getOrderId()));
    }

    @Override
    public void save(String key, String fingerprint, Long orderId) {
        // saveAndFlush: UNIQUE 제약 위반을 커밋 시점이 아니라 "지금" 발견하기 위해 즉시 INSERT 한다.
        repository.saveAndFlush(new IdempotencyRecord(key, fingerprint, orderId, LocalDateTime.now().plus(ttl)));
    }

    /** 멱등키는 영원히 보관할 필요가 없다. 클라이언트가 재시도할 수 있는 기간(TTL)이 지나면 정리한다. */
    @Scheduled(fixedDelayString = "${order.idempotency.cleanup-interval:10m}")
    @Transactional
    public void deleteExpired() {
        int deleted = repository.deleteExpired(LocalDateTime.now());
        if (deleted > 0) {
            log.info("만료된 멱등키 {}건 삭제", deleted);
        }
    }
}
