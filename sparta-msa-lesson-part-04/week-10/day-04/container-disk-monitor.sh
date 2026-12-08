#!/bin/bash
# 실행 중인 컨테이너마다 쓰기 레이어 크기와 큰 디렉터리 상위 5개를 출력한다.

echo "=== Container Disk Usage Details ==="
docker ps --format "{{.Names}}" | while read -r container; do
    echo "Container: $container"
    docker ps -s --filter "name=^${container}$" --format "Size: {{.Size}}"
    echo "Top 5 largest directories:"
    # -x: 다른 파일시스템(/proc 등)은 건너뜀, 2>/dev/null: 권한 오류 숨김
    docker exec "$container" sh -c 'du -xh / 2>/dev/null | sort -hr | head -n 5'
    echo "------------------------"
done
