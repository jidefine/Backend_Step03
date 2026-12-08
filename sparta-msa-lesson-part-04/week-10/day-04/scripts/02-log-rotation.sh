#!/bin/bash
# 교안 4일차 실습 "로그 로테이션 적용하기"
# 사용법: cd week-10/day-04 && ./scripts/02-log-rotation.sh

step() { printf '\n========== %s ==========\n' "$1"; }

step "로그 로테이션 (max-size=10m, max-file=3)"
docker run -d \
  --name=log-rotation-test \
  --log-opt max-size=10m \
  --log-opt max-file=3 \
  ubuntu:24.04 bash -c 'while true; do echo "$(date) - Writing logs to fill up space..."; sleep 1; done'
sleep 3
# 설정이 적용됐는지 확인: {"Type":"json-file","Config":{"max-file":"3","max-size":"10m"}}
docker inspect log-rotation-test --format '{{json .HostConfig.LogConfig}}'
docker logs --tail 5 log-rotation-test
docker rm -f log-rotation-test

step "로테이션 동작 확인 (max-size=10k, max-file=2 로 작게 잡아 바로 확인)"
# 1줄 약 100B 를 2,000줄 쓰면 출력은 약 200KB 지만, 로테이션으로 최대 10k x 2 만 남는다
docker run -d --name rotation-small --log-opt max-size=10k --log-opt max-file=2 alpine \
  sh -c 'for i in $(seq 1 2000); do echo "line $i - padding padding padding padding padding padding padding padding"; done'
docker wait rotation-small > /dev/null
echo "남아 있는 로그 줄 수: $(docker logs rotation-small 2>&1 | wc -l | tr -d ' ') / 2000"
echo "가장 오래 남은 줄: $(docker logs rotation-small 2>&1 | head -1)"
docker rm -f rotation-small
