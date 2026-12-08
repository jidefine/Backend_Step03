CREATE TABLE outbox_event
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(64) NOT NULL UNIQUE COMMENT '외부 API 중복 호출을 막기 위한 키',
    event_type      VARCHAR(50) NOT NULL COMMENT '예: PAYMENT_REQUEST',
    payload         TEXT        NOT NULL COMMENT '외부 API 호출에 필요한 데이터',
    status          VARCHAR(20) NOT NULL COMMENT 'READY, SENT, FAILED',
    retry_count     INT         NOT NULL DEFAULT 0,
    created_at      DATETIME    NOT NULL COMMENT '생성 일시',
    updated_at      DATETIME    NOT NULL COMMENT '수정 일시'
);
