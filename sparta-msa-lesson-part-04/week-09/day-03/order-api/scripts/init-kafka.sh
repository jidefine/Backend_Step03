#!/bin/bash
# 토픽 목록과 order-event, order-event.DLT 의 파티션 구성을 확인한다. (토픽은 애플리케이션이 NewTopic Bean 으로 생성)
# DLT 는 원본과 같은 파티션 번호로 보내므로 파티션 수가 원본(3) 이상이어야 한다.
# 실행 위치: week-09/day-03/order-api

KAFKA_BIN=/opt/kafka/bin

docker compose exec -T kafka $KAFKA_BIN/kafka-topics.sh --bootstrap-server localhost:9092 --list
for topic in order-event order-event.DLT; do
  docker compose exec -T kafka $KAFKA_BIN/kafka-topics.sh --bootstrap-server localhost:9092 --describe --topic "$topic"
done
