#!/bin/bash
# 교안 4일차 실습: docker stats, docker events
# 사용법: cd week-10/day-04 && ./scripts/03-docker-stats.sh

step() { printf '\n========== %s ==========\n' "$1"; }

step "docker stats"
docker run -d --name stats-test --memory 256m nginx
sleep 2
# 교안의 docker stats(실시간, Ctrl+C 로 종료) 대신 한 번만 측정
docker stats --no-stream stats-test
docker stats --no-stream --format "table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}\t{{.MemPerc}}\t{{.NetIO}}"

step "docker events (재시작 시 kill, die, stop, start, restart 이벤트)"
# 교안의 터미널 1 / 터미널 2 를 백그라운드 실행으로 대신한다
docker events --filter container=stats-test --format '{{.Action}}' > events.tmp &
EVENTS_PID=$!
sleep 1
docker restart stats-test
sleep 2
kill "$EVENTS_PID"
tr '\n' ' ' < events.tmp; echo
rm -f events.tmp

docker rm -f stats-test
