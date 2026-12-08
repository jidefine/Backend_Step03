#!/bin/bash
# 사용법: ./monitor-logs.sh <컨테이너 이름> [임계값(라인 수, 기본 1000)]

CONTAINER_NAME=$1
THRESHOLD=${2:-1000}

if [ -z "$CONTAINER_NAME" ]; then
    echo "사용법: $0 <컨테이너 이름> [임계값]"
    exit 1
fi

# 무한 루프로 계속 모니터링 (Ctrl+C 로 종료)
while true; do
    CURRENT_TIME=$(date "+%Y-%m-%d %H:%M:%S")

    # 현재 컨테이너의 로그 라인 수 (2>&1: stderr 로그까지 포함, tr: macOS wc 의 공백 제거)
    LOG_SIZE=$(docker logs "$CONTAINER_NAME" 2>&1 | wc -l | tr -d ' ')

    if [ "$LOG_SIZE" -gt "$THRESHOLD" ]; then
        echo "[$CURRENT_TIME] Warning: Log size ($LOG_SIZE lines) exceeds threshold ($THRESHOLD) for $CONTAINER_NAME"
    else
        echo "[$CURRENT_TIME] Log size ($LOG_SIZE lines) is normal for $CONTAINER_NAME"
    fi

    sleep 1
done
