#!/bin/bash
# 사용법: ./advanced-monitor-logs.sh <컨테이너 이름> [임계값(라인 수, 기본 1000)] [검사 주기(초, 기본 30)]

CONTAINER_NAME=$1
THRESHOLD=${2:-1000}
INTERVAL=${3:-30}
LOG_FILE="container_logs.txt"
ALERTED=0   # 이미 경고를 보냈는지 기억 (0: 아직, 1: 보냄)

if [ -z "$CONTAINER_NAME" ]; then
    echo "사용법: $0 <컨테이너 이름> [임계값] [검사 주기]"
    exit 1
fi

now() {
    date "+%Y-%m-%d %H:%M:%S"
}

is_running() {
    # 이름이 정확히 일치하는 실행 중 컨테이너만 찾는다 (grep 은 이름 일부만 같아도 일치해 버림)
    [ -n "$(docker ps -q --filter "name=^${CONTAINER_NAME}$")" ]
}

monitor_logs() {
    CURRENT_TIME=$(now)
    LOG_LINES=$(docker logs "$CONTAINER_NAME" 2>&1 | wc -l | tr -d ' ')
    # 로그 파일은 Docker 호스트(macOS/Windows 에서는 Docker VM) 안에 있으므로 du 대신 출력 바이트 수로 계산한다
    LOG_BYTES=$(docker logs "$CONTAINER_NAME" 2>&1 | wc -c | tr -d ' ')

    echo "[$CURRENT_TIME] Container: $CONTAINER_NAME, Log lines: $LOG_LINES, Log size: $((LOG_BYTES / 1024)) KB" >> "$LOG_FILE"

    if [ "$LOG_LINES" -gt "$THRESHOLD" ]; then
        # 처음 임계값을 넘었을 때만 경고와 백업 (매 검사마다 백업 파일이 쌓이는 것 방지)
        if [ "$ALERTED" -eq 0 ]; then
            MESSAGE="[$CURRENT_TIME] Warning: Container $CONTAINER_NAME has exceeded log threshold ($LOG_LINES > $THRESHOLD lines)"
            echo "$MESSAGE" >> "$LOG_FILE"
            echo "$MESSAGE"     # 화면에도 출력

            # 로그 백업 (파일명에 공백/콜론이 들어가지 않도록 타임스탬프 형식 지정)
            BACKUP_FILE="${CONTAINER_NAME}_logs_$(date +%Y%m%d_%H%M%S).txt"
            docker logs "$CONTAINER_NAME" > "$BACKUP_FILE" 2>&1
            echo "[$CURRENT_TIME] Backup saved: $BACKUP_FILE" >> "$LOG_FILE"
            ALERTED=1
        fi
    else
        ALERTED=0
    fi
}

# 메인 모니터링 루프 (Ctrl+C 로 종료)
while true; do
    if is_running; then
        monitor_logs
    else
        echo "[$(now)] Container $CONTAINER_NAME is not running!" >> "$LOG_FILE"
    fi
    sleep "$INTERVAL"
done
