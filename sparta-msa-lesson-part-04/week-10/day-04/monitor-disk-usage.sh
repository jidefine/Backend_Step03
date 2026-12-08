#!/bin/bash
# Docker 리소스 종류별 디스크 사용량을 주기적으로 출력한다. (Ctrl+C 로 종료)

while true; do
    echo "=== Docker 디스크 사용량 모니터링 === ($(date))"

    echo "1. 리소스 종류별 사용량 (Images / Containers / Local Volumes / Build Cache):"
    docker system df

    echo -e "\n2. 컨테이너별 쓰기 레이어 크기 (SIZE = 컨테이너가 추가로 쓴 데이터, virtual = 이미지 포함):"
    docker ps --size --format "table {{.Names}}\t{{.Size}}\t{{.State}}"

    echo "======================================="
    sleep 60
done
