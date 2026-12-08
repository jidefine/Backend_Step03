package com.ecommerce.order.application;

import java.util.Optional;

/** 멱등키 저장소 포트. 구현(DB, Redis)은 infrastructure 계층이 담당한다. */
public interface IdempotencyStore {

    Optional<StoredResult> find(String key);

    /** 같은 키가 이미 저장돼 있으면 DuplicateKeyException 계열 예외를 던진다. */
    void save(String key, String fingerprint, Long orderId);

    record StoredResult(String fingerprint, Long orderId) {
    }
}
