# Week 09 Day 01 - 모놀리틱 → MSA 분해 실습

| 폴더 | 설명 | 포트 |
|---|---|---|
| `ecommece-monolithic` | 분해 전 모놀리틱 (User/Product/Order 가 하나의 DB 공유) | 8080 |
| `mas-user-api` | 사용자 서비스 (`userdb`) | 8081 |
| `mas-product-api` | 상품/재고 서비스 (`productdb`) | 8082 |
| `mas-order-api` | 주문 서비스 (`orderdb`) | 8083 |

세 서비스는 서로의 DB 를 직접 조회하지 않고, Kafka 이벤트로 **Choreography Saga** 를 구성합니다.

```
[order-api]  ORDER_CREATED ──▶ order-event
[user-api]   order-event 구독 → 사용자 검증 → USER_VALIDATED / USER_VALIDATION_FAILED ──▶ user-event
[product-api] user-event 구독 → 재고 예약 → PRODUCT_RESERVED / PRODUCT_RESERVE_FAILED ──▶ product-event
[order-api]  user-event, product-event 구독 → COMPLETED 또는 CANCELLED(보상 트랜잭션)
```

## 실행

```shell
cd week-09/day-01
docker compose up --build -d

# (선택) 토픽 확인
./scripts/init-kafka.sh

# Saga 성공 / 실패 시나리오 실행
./scripts/saga-test.sh

# 이벤트 흐름 관찰 (토픽별로 새 터미널에서 실행)
./scripts/consumer.sh order-event
./scripts/consumer.sh user-event
./scripts/consumer.sh product-event
```

## 서비스별 실행 (폴더별 docker-compose.yml)

각 서비스 폴더에는 **자기 서비스와 자기 DB만** 담은 `docker-compose.yml` 이 있습니다.
Kafka 는 세 서비스가 함께 쓰는 브로커이므로 상위 폴더에서 먼저 띄우고, 각 서비스는 `msa-ecommerce-network` 네트워크로 Kafka 에 붙습니다.

```shell
cd week-09/day-01
docker compose up -d kafka                                  # 공용 Kafka + msa-ecommerce-network 생성

(cd ecommece-monolithic && docker compose up --build -d)    # (참고) 분해 전 모놀리틱, 8080
(cd mas-user-api    && docker compose up --build -d)        # user-api    + userdb    (8081, 3306)
(cd mas-product-api && docker compose up --build -d)        # product-api + productdb (8082, 3307)
(cd mas-order-api   && docker compose up --build -d)        # order-api   + orderdb   (8083, 3308)

./scripts/saga-test.sh                                      # 같은 Saga 시나리오가 동작해야 한다
```

- 상위 `docker-compose.yml` 로 전체를 띄운 상태와 **동시에 실행하지 마세요.** 같은 포트를 사용합니다.
- 종료: 각 서비스 폴더에서 `docker compose down -v`, 마지막으로 상위 폴더에서 `docker compose down -v`

## Swagger

- User : http://localhost:8081/swagger-ui/index.html
- Product : http://localhost:8082/swagger-ui/index.html
- Order : http://localhost:8083/swagger-ui/index.html

## 종료

```shell
docker compose down -v
```
