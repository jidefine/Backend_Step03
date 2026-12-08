#!/bin/bash
# 컨슈머 그룹의 파티션별 커밋 오프셋과 LAG(아직 처리하지 못한 메시지 수)을 확인한다.

docker compose exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 \
  --describe --group order-api
