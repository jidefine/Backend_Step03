#!/bin/bash
# 1초마다 표준 출력(stdout)으로 로그를 남긴다. docker logs 는 PID 1 의 stdout/stderr 를 수집한다.

while true; do
    echo "$(date '+%Y-%m-%d %H:%M:%S') INFO  Application log: Process running"
    echo "$(date '+%Y-%m-%d %H:%M:%S') INFO  Memory usage: $(free -m | awk '/Mem/ {print $3}') MB"
    sleep 1
done
