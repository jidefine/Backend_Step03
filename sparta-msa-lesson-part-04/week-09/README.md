# Week 09 - MSA 전환 · 이벤트 시스템 · 운영

| 일차 | 주제 | 실습 코드 |
|---|---|---|
| Day 01 | **MSA 전환과 Saga 패턴**<br>MSA vs 모놀리틱, 도입 전략, 성공·실패 사례, 메시징 시스템(Kafka, RabbitMQ), Saga 패턴, 모놀리틱 → MSA 분해 | [`day-01`](day-01) |
| Day 02 | **DDD와 서비스 디스커버리**<br>DDD 전략적 설계(바운디드 컨텍스트, 컨텍스트 매핑), 전술적 설계(애그리거트, VO, 도메인 서비스·이벤트), DDD·TDD·BDD, **DDD 레이어드 아키텍처**, **Spring Cloud Eureka** 서비스 디스커버리 | [`day-02`](day-02) |
| Day 03 | **분산 데이터와 Kafka 이벤트**<br>Database-per-Service, 저장소 선택, 최종적 일관성, **Kafka 이벤트 시스템 설계**(Outbox, 전달 보장, DLT), **멱등키 설계**, Event Sourcing | [`day-03/order-api`](day-03/order-api) |
| Day 04 | **분산 추적과 메트릭**<br>Micrometer Tracing + Zipkin, Spring Boot Metrics, Prometheus 메트릭 수집, Grafana 대시보드와 PromQL, OpenTelemetry Collector | [`day-04`](day-04) |

## 실습 코드 구성

```
week-09
├── day-01
│   ├── ecommece-monolithic      # 분해 전 모놀리틱 (하나의 DB, 하나의 트랜잭션)
│   ├── mas-user-api             # 8081  ┐
│   ├── mas-product-api          # 8082  ├─ Kafka Choreography Saga
│   ├── mas-order-api            # 8083  ┘
│   ├── scripts                  # saga-test.sh, consumer.sh
│   └── docker-compose.yml
├── day-02
│   ├── order-api-ddd            # DDD 4계층 레이아웃 (H2, Docker 불필요)
│   └── eureka                   # eureka-server + product-api(×2) + order-api + zipkin
├── day-03
│   └── order-api                # DDD + Idempotency-Key + Outbox + 멱등 컨슈머 + DLT
└── day-04
    ├── order-api-zipkin         # HTTP → Kafka → Consumer 분산 추적
    ├── order-api-prometheus     # Actuator + Prometheus + Grafana (Prometheus 가 직접 Pull)
    └── order-api-otel           # Micrometer OTLP + OTel Collector + Prometheus + Grafana
```

## 사전 준비

- JDK 21
- Docker / Docker Compose (`docker compose` v2 명령 기준)
- Day 02 `order-api-ddd` 예제와 모든 `./gradlew test` 는 Docker 없이 실행됩니다.
