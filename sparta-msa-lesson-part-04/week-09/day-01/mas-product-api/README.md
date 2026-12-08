# MSA Product API

Week 09 Day 01 실습의 Product 서비스입니다. (포트 `8082`)

전체 실행 방법과 Saga 흐름은 상위 폴더의 [README](../README.md) 를 참고하세요.

- API : `http://localhost:8082/api/products`
- Swagger : `http://localhost:8082/swagger-ui/index.html`

## 단독 실행 (이 폴더의 docker-compose.yml)

```shell
cd week-09/day-01 && docker compose up -d kafka     # 공용 Kafka 먼저
cd mas-product-api && docker compose up --build -d      # product-api + productdb
docker compose down -v                             # 종료
```
