# Order API (Eureka Client)

DDD 예제(`day-02/order-api-ddd`)에서 **ProductCatalog 어댑터만 교체**한 버전입니다.

- `InMemoryProductCatalog` (`order-api-ddd`) → `RestClientProductCatalog` (Eureka + @LoadBalanced RestClient)
- domain / application 계층 코드는 변경 없음
