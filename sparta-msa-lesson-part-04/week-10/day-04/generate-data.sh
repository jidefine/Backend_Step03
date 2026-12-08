#!/bin/bash
# disk-test-1 컨테이너 안에 100MB 파일 10개(총 1GB)를 만든다.

for i in $(seq 1 10); do
    echo "Generating data file $i..."
    docker exec disk-test-1 dd if=/dev/zero of=/tmp/file$i bs=1M count=100
    sleep 1
done
