#!/bin/bash
# API 멱등키 동작 확인: 같은 키로 3번 요청 → 주문은 1건, 두 번째부터는 Idempotent-Replayed: true

KEY=$(uuidgen)
BODY='{"userId":1,"productId":1,"quantity":2}'

for i in 1 2 3; do
  echo "요청 $i (Idempotency-Key: $KEY)"
  curl -s -i -X POST http://localhost:8083/api/orders \
    -H "Content-Type: application/json" \
    -H "Idempotency-Key: $KEY" \
    -d "$BODY" | grep -E "HTTP/|Idempotent-Replayed|\"id\""
  echo
done

echo "같은 키 + 다른 본문 → 422 기대"
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" -H "Idempotency-Key: $KEY" \
  -d '{"userId":1,"productId":1,"quantity":99}'

echo "Idempotency-Key 헤더 없음 → 400 기대"
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d "$BODY"

sleep 2
echo "Outbox 상태:"; curl -s http://localhost:8083/api/outbox; echo
echo "사용자 1 주문 통계:"; curl -s http://localhost:8083/api/stats/users/1; echo
