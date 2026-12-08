# Week 09 Day 02 - Spring Cloud Eureka (서비스 디스커버리)

| 서비스 | 역할 | 포트 |
|---|---|---|
| `eureka-server` | 서비스 레지스트리 (대시보드) | 8761 |
| `product-api` | Eureka Client, **2개 인스턴스** | (내부 8082) |
| `order-api` | Eureka Client, `http://product-api` 이름으로 상품 조회 | 8083 |
| `zipkin` | order-api → product-api 호출 추적 | 9411 |

```
order-api ──(1) product-api 어디 있어?──▶ eureka-server
          ◀─(2) [172.18.0.4:8082, 172.18.0.5:8082]─
          ──(3) 라운드로빈으로 하나 골라 HTTP 호출 ──▶ product-api #1 / #2
```

## 실행

```shell
cd week-09/day-02/eureka
docker compose up --build -d
```

## 실습

```shell
# 1. Eureka 대시보드에서 ORDER-API 1개, PRODUCT-API 2개 등록 확인
open http://localhost:8761

# 2. order-api 가 보는 product-api 인스턴스 목록
curl http://localhost:8083/api/discovery/services/product-api

# 3. 로드밸런싱: 응답한 인스턴스가 번갈아 나타난다
curl "http://localhost:8083/api/discovery/load-balancing?count=6"

# 4. 주문 생성 (order-api 가 Eureka 로 product-api 를 찾아 가격 조회)
curl -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"lines":[{"productId":2,"quantity":1},{"productId":1,"quantity":2}],
       "shippingAddress":{"zipCode":"06236","address1":"서울시 강남구 테헤란로 1","address2":"10층"}}'

# 5. 스케일 아웃 / 장애: 인스턴스 수를 바꾸고 몇 초 뒤 2~3번을 다시 실행
docker compose up -d --scale product-api=3
docker compose up -d --scale product-api=0     # 주문 시 503 Service Unavailable
docker compose up -d --scale product-api=2

# 6. 분산 추적: Zipkin 에서 order-api → product-api 로 이어지는 Trace 확인
open http://localhost:9411
```

### 느린 서비스 찾기 (Zipkin)

`docker-compose.yml` 의 `PRODUCT_SIMULATED_LATENCY_MS` 를 `1500` 으로 바꾸고 다시 띄운 뒤 주문을 생성하면,
Zipkin 타임라인에서 `product-api` Span 이 전체 시간의 대부분을 차지하는 것을 볼 수 있습니다.

```shell
docker compose up -d product-api
```

## 종료

```shell
docker compose down
```
