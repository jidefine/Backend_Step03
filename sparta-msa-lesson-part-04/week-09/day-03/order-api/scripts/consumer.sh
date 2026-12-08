#!/bin/bash
# 사용법: ./scripts/consumer.sh [토픽명]   (기본값: order-event, DLT 확인: order-event.DLT)

TOPIC=${1:-order-event}

docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 \
  --topic "$TOPIC" \
  --from-beginning \
  --property print.key=true \
  --property print.partition=true \
  --property print.headers=true
