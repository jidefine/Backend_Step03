#!/bin/bash
# 사용법: ./scripts/consumer.sh [토픽명]   (기본값: order-event)
# key 와 partition 정보를 함께 출력해 "같은 orderId 는 같은 파티션" 인지 확인할 수 있다.

TOPIC=${1:-order-event}

docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 \
  --topic "$TOPIC" \
  --from-beginning \
  --property print.key=true \
  --property print.partition=true
