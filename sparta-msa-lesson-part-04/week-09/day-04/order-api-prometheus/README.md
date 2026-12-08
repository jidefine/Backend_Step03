# Week 09 Day 04 - Order API + Prometheus & Grafana

## 실행

```shell
cd week-09/day-04/order-api-prometheus
docker compose up --build -d
```

| 구성요소 | 주소 |
|---|---|
| Order API (Swagger) | http://localhost:8083/swagger-ui/index.html |
| 메트릭 원본 | http://localhost:8083/actuator/prometheus |
| Prometheus | http://localhost:9090 (Status > Target health 에서 `spring-boot` 잡이 UP 인지 확인) |
| Grafana | http://localhost:3000 (admin / admin) → Dashboards > Spring Boot > Spring Boot Order API Metrics |

Grafana 의 Prometheus 데이터소스와 대시보드는 `grafana/provisioning` 으로 자동 등록됩니다.

## 트래픽 발생

Prometheus 는 5초마다 수집하므로, 한순간에 몰아서 보내기보다 **나눠서** 보내야 `rate()` 그래프(RPS, p95)가 잘 보입니다.

```shell
for i in $(seq 1 50); do
  curl -s -X POST http://localhost:8083/api/orders \
    -H "Content-Type: application/json" \
    -d "{\"userId\":1,\"productId\":1,\"quantity\":$((RANDOM % 5 + 1))}" > /dev/null
  sleep 0.2
done
```

## 확인

1. http://localhost:8083/actuator/prometheus 에서 `order_created_count_total` 이 50 인지 확인합니다.
   ```shell
   curl -s http://localhost:8083/actuator/prometheus | grep order_created_count_total
   ```
2. http://localhost:9090 의 **Query** 에 `rate(http_server_requests_seconds_count[1m])` 을 입력하고 **Graph** 탭을 엽니다.
3. Grafana 대시보드에서 주문 생성 수, RPS, p95 패널이 움직이는지 확인합니다.

| 비즈니스 메트릭 (Micrometer) | Prometheus 노출 이름 | 타입 |
|---|---|---|
| `order.created.count` | `order_created_count_total` | Counter |
| `order.create.duration` | `order_create_duration_seconds_count`, `_sum`, `_max`, `_bucket` | Timer (히스토그램) |
| `order.quantity` | `order_quantity_count`, `_sum`, `_max` | DistributionSummary |

## 테스트 (Docker 불필요)

```shell
./gradlew test
```
