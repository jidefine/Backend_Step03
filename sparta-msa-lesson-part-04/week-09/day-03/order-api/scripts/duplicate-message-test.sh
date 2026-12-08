#!/bin/bash
# 컨슈머 멱등성 확인: "같은 eventId" 의 메시지를 3번 직접 발행해도 통계는 1번만 반영되어야 한다.
# 이어서 JSON 이 아닌 메시지를 보내 DLT 로 격리되는지 확인한다.

EVENT_ID=$(uuidgen)
MESSAGE="100|{\"eventId\":\"$EVENT_ID\",\"eventType\":\"ORDER_CREATED\",\"eventVersion\":1,\"aggregateType\":\"ORDER\",\"aggregateId\":\"100\",\"occurredAt\":\"2026-01-01T10:00:00\",\"payload\":{\"orderId\":100,\"userId\":99,\"productId\":1,\"quantity\":3}}"

for i in 1 2 3; do
  echo "$MESSAGE" | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh \
    --bootstrap-server localhost:9092 --topic order-event \
    --property parse.key=true --property "key.separator=|"
done

echo "100|this-is-not-json" | docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:9092 --topic order-event \
  --property parse.key=true --property "key.separator=|"

sleep 3
echo "사용자 99 통계 (orderCount=1, totalQuantity=3 이어야 함):"
curl -s http://localhost:8083/api/stats/users/99; echo
echo "DLT 확인: ./scripts/consumer.sh order-event.DLT"
