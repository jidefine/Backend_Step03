# Week 09 Day 03 - Order API (Kafka 이벤트 시스템 + 멱등성)

2일차의 DDD 레이아웃 위에 **Kafka 기반 이벤트 시스템**을 올린 예제입니다.

| 주제 | 구현 위치 |
|---|---|
| API 멱등키 (`Idempotency-Key` 헤더) | `application/OrderService`, `infrastructure/idempotency` |
| Transactional Outbox (DB 커밋과 이벤트 발행의 원자성) | `infrastructure/outbox` |
| 이벤트 메시지 계약 (Envelope, Key=orderId) | `infrastructure/messaging/EventEnvelope` |
| 멱등 컨슈머 (`processed_events`) | `infrastructure/stats/UserOrderStatsService` |
| 재시도 + Dead Letter Topic | `infrastructure/messaging/KafkaConfig` |

```
presentation ──▶ application ──▶ domain ◀── infrastructure
 (HTTP)          (유스케이스)      (규칙)       (JPA, Kafka, Outbox)
```

## 실행

```shell
cd week-09/day-03/order-api
docker compose up --build -d          # MySQL, Kafka, order-api
./scripts/init-kafka.sh                # order-event, order-event.DLT 파티션 확인
```

- Swagger : http://localhost:8083/swagger-ui/index.html

## 실습 단계

```shell
# 1단계: 구조 파악과 실행 (위의 "실행" 참고)

# 2단계: API 멱등키로 중복 주문 막기 - 같은 키로 여러 번 요청해도 주문은 1건 (같은 키 + 다른 본문 422, 헤더 없음 400)
./scripts/idempotency-test.sh
curl -s http://localhost:8083/api/outbox            # status=PUBLISHED, 주문 1건당 이벤트 1건
curl -s http://localhost:8083/api/stats/users/1     # orderCount=1, totalQuantity=2

# 3단계: 중복 메시지와 Poison Pill 격리 - 같은 eventId 3번 발행 → 통계 1번만 반영, 깨진 메시지는 DLT 로
./scripts/duplicate-message-test.sh
./scripts/consumer.sh order-event.DLT
docker compose logs -f order-api       # 처리 완료 / 이미 처리한 이벤트라 건너뜀 / DLT 메시지 격리됨

# 4단계: 주문 취소 이벤트와 컨슈머 LAG
curl -X POST http://localhost:8083/api/orders/1/cancel \
  -H "Content-Type: application/json" -d '{"reason":"단순 변심"}'
curl -s http://localhost:8083/api/stats/users/1     # ORDER_CANCELLED 반영, orderCount=0
./scripts/consumer.sh order-event
./scripts/consumer-group.sh                         # 파티션별 CURRENT-OFFSET, LOG-END-OFFSET, LAG

# 5단계: Kafka 장애에도 이벤트가 사라지지 않는지 확인 (Outbox)
docker compose stop kafka
curl -s -X POST http://localhost:8083/api/orders -H "Content-Type: application/json" \
  -H "Idempotency-Key: $(uuidgen)" -d '{"userId":2,"productId":1,"quantity":1}'   # 주문은 성공(201)
curl -s http://localhost:8083/api/outbox     # 새 이벤트는 PENDING, attemptCount 증가, lastError 기록
docker compose start kafka
curl -s http://localhost:8083/api/outbox     # 잠시 후 PUBLISHED 로 바뀜
```

## 6단계: 자동화 테스트 (Docker 불필요 - Embedded Kafka + H2)

```shell
./gradlew test
```

## 종료

```shell
docker compose down -v
```
