# MSA Order API

Week 09 Day 01 실습의 Order 서비스입니다. (포트 `8083`)

전체 실행 방법과 Saga 흐름은 상위 폴더의 [README](../README.md) 를 참고하세요.

- API : `http://localhost:8083/api/orders`
- Swagger : `http://localhost:8083/swagger-ui/index.html`

## 단독 실행 (이 폴더의 docker-compose.yml)

```shell
cd week-09/day-01 && docker compose up -d kafka     # 공용 Kafka 먼저
cd mas-order-api && docker compose up --build -d      # order-api + orderdb
docker compose down -v                             # 종료
```
