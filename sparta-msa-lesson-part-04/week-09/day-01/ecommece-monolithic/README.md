# e-commerce monolithic

Week 09 Day 01 실습에서 MSA 로 분해하기 **전(Before)** 의 모놀리틱 이커머스 애플리케이션입니다.
User / Product / Order 가 하나의 프로젝트, 하나의 DB(`ecommerce`)를 공유합니다.

## 실행

```shell
docker compose up --build
```

## API 테스트

```shell
# 1. 사용자 생성
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"username":"wonder","email":"wonder@example.com","password":"1234"}'

# 2. 상품 생성
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"coffee coupon","description":"아메리카노","price":5000,"stock":100}'

# 3. 주문 생성 (재고 차감 + 주문 저장이 하나의 트랜잭션으로 처리됨)
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"shippingAddress":"서울시 강남구","items":[{"productId":1,"quantity":2}]}'

# 4. 주문 조회
curl http://localhost:8080/api/orders/1
curl http://localhost:8080/api/orders/user/1
```
