# Week 09 Day 02 - Order API (DDD 레이어드 아키텍처)

1일차 주문 서비스를 **DDD 4계층(presentation / application / domain / infrastructure)** 으로 다시 설계한 예제입니다.
H2 인메모리 DB 를 사용하므로 Docker 없이 바로 실행됩니다.

```
presentation ──▶ application ──▶ domain ◀── infrastructure
 (HTTP, DTO)      (유스케이스)     (규칙)      (JPA, 카탈로그, 이벤트 핸들러)
```

| 개념 | 구현 위치 |
|---|---|
| 애그리거트 루트 / 내부 엔티티 | `domain/model/Order`, `domain/model/OrderLine` |
| Value Object (record) | `domain/model/Money`, `domain/model/ShippingAddress` |
| 도메인 서비스 | `domain/service/ShippingFeePolicy` (30,000원 이상 무료 배송) |
| 도메인 이벤트 | `domain/event/*`, `infrastructure/event/OrderEventLogger` |
| 리포지토리 포트 / 어댑터 | `domain/repository/OrderRepository`, `infrastructure/persistence/OrderRepositoryAdapter` |
| 외부 컨텍스트 포트 (ACL) | `application/port/ProductCatalog`, `infrastructure/catalog/InMemoryProductCatalog` |

## 실행

```shell
cd week-09/day-02/order-api-ddd
./gradlew bootRun
```

- Swagger : http://localhost:8083/swagger-ui/index.html
- H2 콘솔 : http://localhost:8083/h2-console (JDBC URL: `jdbc:h2:mem:orderdb`, user: `sa`)
- 상품(InMemoryProductCatalog): `1` 커피 쿠폰 5,000원, `2` 텀블러 25,000원, `3` 원두 1kg 18,000원

## 시나리오

```shell
# 1) 주문 생성: 텀블러 1개 + 커피 쿠폰 2개 = 35,000원, 30,000원 이상이므로 배송비 0원
curl -s -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,
       "lines":[{"productId":2,"quantity":1},{"productId":1,"quantity":2}],
       "shippingAddress":{"zipCode":"06236","address1":"서울시 강남구 테헤란로 1","address2":"10층"}}'

# 2) 주문 생성: 커피 쿠폰 1개 = 5,000원, 배송비 3,000원이 붙어 총 8,000원
curl -s -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"lines":[{"productId":1,"quantity":1}],
       "shippingAddress":{"zipCode":"06236","address1":"서울시 강남구 테헤란로 1"}}'

# 3) 배송지 변경 (PENDING 상태이므로 가능)
curl -s -X PATCH http://localhost:8083/api/orders/1/shipping-address \
  -H "Content-Type: application/json" \
  -d '{"zipCode":"04524","address1":"서울시 중구 세종대로 110","address2":"3층"}'

# 4) 수량 변경: 2번 주문의 커피 쿠폰을 6개로 바꾸면 상품 금액 30,000원, 배송비 0원, 총 30,000원
#    루트(Order)가 배송비와 총액을 함께 다시 계산한다
curl -s -X PATCH http://localhost:8083/api/orders/2/lines/1 \
  -H "Content-Type: application/json" -d '{"quantity":6}'

# 5) 주문 확정, 6) 확정된 주문 취소 시도: 도메인 규칙 위반으로 409 Conflict
curl -s -X POST http://localhost:8083/api/orders/1/complete
curl -s -X POST http://localhost:8083/api/orders/1/cancel \
  -H "Content-Type: application/json" -d '{"reason":"단순 변심"}'

# 7) 존재하지 않는 상품으로 주문: 400 Bad Request (quantity를 0으로 보내도 400)
curl -s -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"lines":[{"productId":999,"quantity":1}],"shippingAddress":{"zipCode":"06236","address1":"서울"}}'
```

| 도메인에서 던진 예외 | HTTP 응답 |
|---|---|
| `IllegalArgumentException` (빈 주문, 수량 0, 없는 상품, 주문에 없는 상품의 수량 변경) | 400 Bad Request |
| `IllegalStateException` (확정된 주문의 취소·수량 변경) | 409 Conflict |
| `OrderNotFoundException` | 404 Not Found |

애플리케이션 로그에서 트랜잭션 커밋 후 도메인 이벤트가 처리되는 것을 확인합니다.

```
[도메인 이벤트] 주문 접수됨: OrderPlacedEvent[orderId=1, userId=1, totalAmount=35000, ...]
[도메인 이벤트] 주문 확정됨: OrderCompletedEvent[orderId=1, ...]
```

## 테스트

```shell
./gradlew test
```

| 테스트 | 교안 주제 | 검증 내용 |
|---|---|---|
| `application/PlaceOrderEventTest` | 도메인 이벤트 (커맨드 → 애그리거트 → 이벤트) | `PlaceOrder` 커맨드 → `Order` → `OrderPlacedEvent`, `CancelOrder` → `OrderCancelledEvent` |
| `architecture/LayeredArchitectureTest` | DDD 4계층 / 의존성 규칙 (DIP) | ArchUnit 으로 계층 간 의존 방향과 계층별 "알면 안 되는 것"(HTTP, JPA, Kafka) 검사 |
| `presentation/OrderApiTest` | 요청 하나가 계층을 지나가는 흐름 | MockMvc 로 API 요청부터 도메인 규칙, HTTP 상태 코드 변환까지 검증 |
| `domain/model/OrderTest` | TDD (Red-Green-Refactor) | Spring 없이 도메인 규칙만 검증 (총액 계산, 빈 주문 거부, 상태 전이, VO 동등성, 배송비 경계값 29,999 / 30,000원) |
| `bdd/CucumberTest` + `features/order_amount.feature` | BDD (Given-When-Then) | Gherkin 시나리오 "할인 쿠폰 적용"(1,000원 + 30% 쿠폰 → 700원), "30,000원 이상 무료 배송"을 Cucumber 로 실행 |

## 교안 개념 ↔ 코드

| 교안 | 코드 |
|---|---|
| 바운디드 컨텍스트 | 이 프로젝트 = 주문(Order) 컨텍스트. 사용자는 `userId`, 상품은 `ProductCatalog` 로만 접근 |
| 컨텍스트 매핑: Anti-Corruption Layer | `application/port/ProductCatalog` (포트) + `infrastructure/catalog/InMemoryProductCatalog` (어댑터) |
| 엔티티 | `Order`, `OrderLine` (ID 로 식별, setter 없이 `complete()` / `cancel()` 로만 상태 변경) |
| 밸류 오브젝트 | `Money`, `ShippingAddress`, `DiscountCoupon` (record, 자가 검증, 값 동등성) |
| 애그리거트 / 루트 | `Order` 가 루트. `OrderLine` 은 루트를 통해서만 생성·변경 |
| 리포지토리 | `domain/repository/OrderRepository` (인터페이스) ← `infrastructure/persistence/OrderRepositoryAdapter` (JPA 구현). `OrderLineRepository` 는 없음 |
| 도메인 서비스 | `domain/service/ShippingFeePolicy` |
| 도메인 이벤트 | `domain/event/*` → `OrderService.publishEvents()` → `infrastructure/event/OrderEventLogger` (`@TransactionalEventListener`) |
| 커맨드 | `application/command/PlaceOrderCommand`, `OrderService.cancelOrder()` 등 |
