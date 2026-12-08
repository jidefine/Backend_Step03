#!/bin/bash
# 교안 4일차 실습 "로그 스트림 확인하기": 로그 드라이버 확인, stdout / stderr 스트림, docker logs 옵션
# 사용법: cd week-10/day-04 && ./scripts/01-log-streams.sh

step() { printf '\n========== %s ==========\n' "$1"; }

step "1. 컨테이너 실행 및 로그 생성 (stdout / stderr 각 10줄)"
docker run --name log-test -d alpine sh -c '
  for i in $(seq 1 10);
  do
    echo "$i: stdout log";
    echo "$i: stderr log" >&2;
  done'
sleep 2

step "로그 드라이버와 로그 파일 위치"
docker inspect log-test --format '{{.HostConfig.LogConfig.Type}}'
docker inspect log-test --format '{{.LogPath}}'
docker info --format '{{.LoggingDriver}}'

step "2. 로그 확인"
docker logs log-test
echo "--- 최근 5줄"
docker logs --tail 5 log-test
echo "--- stdout 로그만 (2>/dev/null)"
docker logs log-test 2>/dev/null
echo "--- stderr 로그만 (1>/dev/null) : 파이프로 넘기기 위해 2>&1 로 합쳐서 센다"
docker logs log-test 2>&1 1>/dev/null | wc -l | tr -d ' '
echo "--- docker logs log-test | grep stderr : 파이프는 stdout 만 넘기므로 0줄"
docker logs log-test 2>/dev/null | grep -c stderr
echo "--- docker logs log-test 2>&1 | grep stderr : 두 스트림 모두 검색"
docker logs log-test 2>&1 | grep -c stderr

step "3. 실시간 로그 스트림 (-f 는 5초만 보고 끊는다)"
docker run -d --name ticker alpine sh -c 'while true; do echo "$(date) tick"; sleep 1; done'
sleep 3
docker logs -f --tail 2 ticker &
FOLLOW_PID=$!
sleep 5
kill "$FOLLOW_PID"     # 교안의 Ctrl+C 와 같은 동작
echo "=> 로그 보기를 멈춰도 컨테이너는 계속 실행: $(docker inspect -f '{{.State.Status}}' ticker)"

step "4. 타임스탬프, 시간으로 거르기"
docker logs --timestamps --tail 2 log-test
echo "--- 최근 1분"
docker logs --since 1m ticker | wc -l | tr -d ' '
SINCE=$(date -u -v-3S '+%Y-%m-%dT%H:%M:%SZ' 2>/dev/null || date -u -d '3 seconds ago' '+%Y-%m-%dT%H:%M:%SZ')
UNTIL=$(date -u '+%Y-%m-%dT%H:%M:%SZ')
echo "--- --since $SINCE --until $UNTIL"
docker logs --since "$SINCE" --until "$UNTIL" ticker

step "docker exec 출력은 docker logs 에 남지 않는다 (/proc/1/fd/1 로 써야 남는다)"
docker exec ticker sh -c 'echo "exec log"'
docker exec ticker sh -c 'echo "manual log" > /proc/1/fd/1'
sleep 1
docker logs ticker 2>&1 | grep -c "exec log"
docker logs ticker 2>&1 | grep "manual log"

step "5. 실습 종료 및 컨테이너 정리"
docker rm -f log-test ticker
