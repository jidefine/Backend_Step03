#!/bin/bash
# Saga 에서 사용하는 토픽을 미리 생성하고 목록을 확인한다.
# 실행 위치: week-09/day-01 (docker-compose.yml 이 있는 폴더)

KAFKA_BIN=/opt/kafka/bin
BOOTSTRAP=localhost:9092

for topic in order-event user-event product-event; do
  docker compose exec -T kafka $KAFKA_BIN/kafka-topics.sh \
    --bootstrap-server $BOOTSTRAP \
    --create --if-not-exists \
    --topic "$topic" \
    --partitions 3 \
    --replication-factor 1
done

docker compose exec -T kafka $KAFKA_BIN/kafka-topics.sh --bootstrap-server $BOOTSTRAP --list
