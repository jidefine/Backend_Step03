# Week 09 Day 04 - Order API + OTel Collector + Prometheus & Grafana

Order API 의 메트릭을 **OpenTelemetry Collector 를 거쳐** Prometheus 로 수집하고 Grafana 로 시각화하는 예제입니다.
같은 앱을 Prometheus 가 직접 Pull 하는 구성은 [`order-api-prometheus`](../order-api-prometheus) 에 있습니다.

```
order-api ──OTLP/HTTP push(:4318, 5초마다)──▶ OTel Collector ──(:8889/metrics)◀── Prometheus(pull) ──▶ Grafana
             micrometer-registry-otlp          otlp → memory_limiter → resource → batch → prometheus
```

| 비교 | order-api-prometheus | order-api-otel (이 예제) |
|---|---|---|
| 앱 의존성 | `micrometer-registry-prometheus` | `micrometer-registry-otlp` |
| 앱이 하는 일 | `/actuator/prometheus` 노출 | Collector 로 OTLP Push |
| Prometheus 수집 대상 | `order-api:8083` | `otel-collector:8889` |
| 앱 생존 신호 | `up{job="spring-boot"}` | `target_info{job="order-api"}` 존재 여부 (`up` 은 Collector 생존만 의미) |

## 실행

```shell
cd week-09/day-04/order-api-otel
docker compose up --build -d
```

| 구성요소 | 주소 |
|---|---|
| Order API (Swagger) | http://localhost:8083/swagger-ui/index.html |
| Collector health | http://localhost:13133 |
| Collector 가 노출하는 앱 메트릭 | http://localhost:8889/metrics |
| Collector 자체 메트릭 | http://localhost:8888/metrics |
| Prometheus | http://localhost:9090 (Status > Target health 에서 `otel-collector`, `otel-collector-self` 잡이 UP 인지 확인) |
| Grafana | http://localhost:3000 (admin / admin) → Dashboards > Spring Boot > Order API Metrics (via OTel Collector) |

## 트래픽 발생

앱은 5초마다 Push 하므로, 한순간에 몰아서 보내기보다 **나눠서** 보내야 `rate()` 그래프가 잘 보입니다.

```shell
for i in $(seq 1 100); do
  curl -s -X POST http://localhost:8083/api/orders \
    -H "Content-Type: application/json" \
    -d "{\"userId\":1,\"productId\":1,\"quantity\":$((RANDOM % 5 + 1))}" > /dev/null
  sleep 0.2
done
```

## 확인

1. Collector 가 메트릭을 받았는지 로그로 확인합니다 (`debug` exporter).
   ```shell
   docker compose logs -f otel-collector | grep '"otelcol.signal": "metrics"'
   # ... "resource metrics": 1, "metrics": 127, "data points": 199
   ```
2. Collector 가 Prometheus 형식으로 바꿔 노출한 값을 확인합니다. `order_created_count_total` 이 100 이어야 합니다.
   ```shell
   curl -s http://localhost:8889/metrics | grep -e '^order_created_count_total' -e '^target_info'
   ```
3. http://localhost:9090 의 **Query** 에 `rate(http_server_requests_seconds_count[1m])` 을 입력하고 **Graph** 탭을 엽니다.
4. Grafana 대시보드에서 앱 패널(힙, RPS, DB 커넥션, 주문 수, p95)과 Collector 패널(처리량, 거부/실패, Push 중인 인스턴스 수)이 움직이는지 확인합니다.
5. `docker compose stop order-api` 후 1분 동안 `up{job="otel-collector"}` 와 `count by (job) (target_info{job!="otel-collector-self"})` 를 비교해 봅니다.
   `up` 은 계속 1 이고, `target_info` 는 Collector 의 `metric_expiration`(1m) 이 지나야 사라집니다.

| 비즈니스 메트릭 (Micrometer) | Collector 를 거친 Prometheus 이름 | 타입 |
|---|---|---|
| `order.created.count` | `order_created_count_total` | Counter |
| `order.create.duration` | `order_create_duration_seconds_count`, `_sum`, `_bucket` | Histogram (`_max` 없음) |
| `order.quantity` | `order_quantity_count`, `_sum`, `_bucket` | Histogram (`_max` 없음) |

## 테스트 (Docker 불필요)

```shell
./gradlew test
```

OTLP Registry 가 쓰이는지, `base-time-unit` 이 seconds 인지, 대시보드가 쓰는 메트릭이 기록되는지 검증합니다.
