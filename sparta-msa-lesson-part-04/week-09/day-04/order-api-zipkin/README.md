# Week 09 Day 04 - Order API + Zipkin 분산 추적

HTTP 요청 → DB 저장 → Kafka 발행 → Kafka 소비까지가 **하나의 Trace ID** 로 이어지는 것을 확인하는 예제입니다.

## 실행

```shell
cd week-09/day-04/order-api-zipkin
docker compose up --build -d
```

## 테스트

```shell
curl -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"productId":1,"quantity":10}'

# 애플리케이션 로그에서 traceId 확인
docker compose logs order-api | grep "주문 이벤트"
```

HTTP 요청 처리, Kafka 발행 콜백, Kafka 소비 로그가 **같은 Trace ID** 를 가지는지 확인합니다.
스레드 이름은 다르지만 `[traceId-spanId]` 의 앞부분(traceId)은 같고 spanId 만 다릅니다.

```
... [-api-producer-1] [6ad359af273fbec1fdd2150f5d5c8375-e5a13cb6741e91dc] ... : 주문 이벤트 발행 성공: ...
... [ntainer#0-0-C-1] [6ad359af273fbec1fdd2150f5d5c8375-6e60615d46fc47bc] ... : 주문 이벤트 수신: ...
```

- Zipkin UI : http://localhost:9411 → RUN QUERY → `order-api: http post /api/orders` 선택
- Swagger : http://localhost:8083/swagger-ui/index.html

```
■ http post /api/orders          HTTP 요청 처리 (응답까지)
  ■ create order                 DB 저장 (@Observed)
  ■ publish order event          이벤트 생성, send() 호출 (@Observed)
    ■ order-event send           브로커 ACK 까지 (HTTP Span 보다 늦게 끝날 수 있음)
       ■ order-event receive     컨슈머 수신 (다른 스레드)
         ■ consume order event   이벤트 처리 (@Observed)
```

## 종료

```shell
docker compose down -v
```
