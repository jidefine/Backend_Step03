package com.ecommerce.order.infrastructure.idempotency;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * API 멱등키 기록.
 * idempotency_key 에 UNIQUE 제약을 걸어 "같은 키는 단 한 번만 처리"를 DB 가 보장하게 한다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "idempotency_keys",
        uniqueConstraints = @UniqueConstraint(name = "uk_idempotency_key", columnNames = "idempotency_key"))
public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(nullable = false)
    private String requestFingerprint;

    private Long orderId;

    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;

    public IdempotencyRecord(String idempotencyKey, String requestFingerprint, Long orderId, LocalDateTime expiresAt) {
        this.idempotencyKey = idempotencyKey;
        this.requestFingerprint = requestFingerprint;
        this.orderId = orderId;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = expiresAt;
    }
}
