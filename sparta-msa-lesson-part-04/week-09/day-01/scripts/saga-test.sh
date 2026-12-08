#!/bin/bash
# 주문 Saga 의 성공 / 실패(보상 트랜잭션) 시나리오를 한 번에 실행한다.

set -e

echo "1) 사용자 생성"
curl -s -X POST http://localhost:8081/api/users \
  -H "Content-Type: application/json" \
  -d '{"username":"wonder","email":"wonder@example.com","password":"1234"}'; echo

echo "2) 상품 생성 (재고 10개)"
curl -s -X POST http://localhost:8082/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"coffee coupon","price":5000,"stock":10}'; echo

echo "3) [성공] 정상 주문 → COMPLETED 가 되어야 함"
curl -s -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"productId":1,"quantity":2}'; echo

echo "4) [실패] 재고 초과 주문 → 보상 트랜잭션으로 CANCELLED 가 되어야 함"
curl -s -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"productId":1,"quantity":999}'; echo

echo "5) [실패] 존재하지 않는 사용자 → CANCELLED 가 되어야 함"
curl -s -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"userId":999,"productId":1,"quantity":1}'; echo

sleep 3
for id in 1 2 3; do
  echo "주문 $id 상태:"; curl -s http://localhost:8083/api/orders/$id; echo
done
echo "남은 재고:"; curl -s http://localhost:8082/api/products/1; echo
