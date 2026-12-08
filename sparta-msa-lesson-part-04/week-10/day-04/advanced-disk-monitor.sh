#!/bin/bash
# 사용법: ./advanced-disk-monitor.sh [임계값(%, 기본 80)] [검사 주기(초, 기본 300)]

LOG_FILE="disk_usage_log.txt"
THRESHOLD_PERCENT=${1:-80}
INTERVAL=${2:-300}

log_message() {
    echo "[$(date '+%Y-%m-%d %H:%M:%S')] $1" | tee -a "$LOG_FILE"
}

get_container_sizes() {
    docker ps -s --format "{{.Names}}: {{.Size}}" | while read -r line; do
        log_message "Container $line"
    done
}

check_disk_usage() {
    # Docker 데이터가 저장되는 디스크의 사용률을 확인한다.
    # macOS/Windows 에서는 Docker 가 VM 안에서 동작하므로 호스트에서 df /var/lib/docker 를 할 수 없다.
    # 컨테이너의 루트(/)는 Docker 데이터 디스크 위에 만들어지므로, 임시 컨테이너 안에서 df 를 실행하면
    # Linux / macOS / Windows 모두 같은 방식으로 사용률을 얻을 수 있다.
    USAGE_PERCENT=$(docker run --rm alpine df -P / | awk 'NR==2 {gsub("%", "", $5); print $5}')

    if [ -z "$USAGE_PERCENT" ]; then
        log_message "디스크 사용률을 확인할 수 없습니다. Docker 가 실행 중인지 확인하세요."
        return
    fi

    log_message "Docker data disk usage: ${USAGE_PERCENT}%"

    if [ "$USAGE_PERCENT" -gt "$THRESHOLD_PERCENT" ]; then
        log_message "Warning: Docker disk usage is at ${USAGE_PERCENT}% (threshold ${THRESHOLD_PERCENT}%)"

        log_message "Top 5 largest containers:"
        docker ps -s --format "{{.Size}}\t{{.Names}}" | sort -hr | head -n 5 | while read -r line; do
            log_message "$line"
        done

        log_message "Recommended cleanup commands:"
        log_message "  docker container prune -f   # 중지된 컨테이너 삭제"
        log_message "  docker image prune -f       # 태그 없는(dangling) 이미지 삭제"
        log_message "  docker builder prune -f     # 빌드 캐시 삭제"
    fi
}

monitor_volumes() {
    log_message "Volume usage:"
    docker volume ls -q | while read -r vol; do
        USAGE=$(docker run --rm -v "$vol":/vol:ro alpine du -sh /vol | cut -f1)
        log_message "Volume $vol: $USAGE"
    done
}

# 메인 모니터링 루프 (Ctrl+C 로 종료)
while true; do
    log_message "=== Starting disk usage check ==="
    check_disk_usage
    get_container_sizes
    monitor_volumes
    log_message "=== Completed disk usage check ==="
    echo
    sleep "$INTERVAL"
done
