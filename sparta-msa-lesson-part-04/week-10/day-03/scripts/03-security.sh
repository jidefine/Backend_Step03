#!/bin/bash
# 교안 3일차 실습: 컨테이너 보안 및 리소스 제한
# 사용법: cd week-10/day-03 && ./scripts/03-security.sh
cd "$(dirname "$0")/.." || exit 1

step() { printf '\n========== %s ==========\n' "$1"; }

step "root 가 아닌 사용자로 실행 (--user)"
docker run --rm alpine:3.20 id                                         # uid=0(root)
docker run --rm --user 1000:1000 alpine:3.20 id                        # uid=1000
docker run --rm --user 1000:1000 alpine:3.20 sh -c "echo hack >> /etc/passwd"   # Permission denied

step "불필요한 권한 제거 (--cap-drop)"
docker run --rm alpine:3.20 sh -c "touch /tmp/a && chown nobody /tmp/a && ls -l /tmp/a"
docker run --rm --cap-drop ALL alpine:3.20 sh -c "touch /tmp/a && chown nobody /tmp/a"   # Operation not permitted
docker run --rm --cap-drop ALL --cap-add CHOWN alpine:3.20 sh -c "touch /tmp/a && chown nobody /tmp/a && echo ok"
docker run --rm --cap-drop ALL alpine:3.20 grep Cap /proc/self/status  # CapEff 0000000000000000

step "읽기 전용 파일 시스템 (--read-only)"
docker run --rm --read-only alpine:3.20 touch /test.txt               # Read-only file system
docker run --rm --read-only --tmpfs /tmp alpine:3.20 sh -c "touch /tmp/ok && echo /tmp 쓰기 가능"

step "권한 상승 방지 (--security-opt no-new-privileges)"
docker run --rm --security-opt no-new-privileges --user 1000:1000 alpine:3.20 id

step "리소스 제한 (--memory, --cpus)"
docker run -d --name limited --memory 256m --cpus 0.5 nginx
sleep 2
docker stats limited --no-stream                                       # MEM LIMIT 256MiB
# 메모리 제한을 넘으면 커널이 프로세스를 종료한다 (OOMKilled)
docker run --name oom-test --memory 50m alpine:3.20 sh -c "tail /dev/zero"
docker inspect oom-test --format '{{.State.OOMKilled}}'                # true
docker rm -f limited oom-test

step "보안 옵션 한 번에 적용하기"
docker run -d --name secure-nginx \
  --user 101:101 \
  --cap-drop ALL \
  --read-only \
  --tmpfs /tmp --tmpfs /var/cache/nginx --tmpfs /var/run \
  --security-opt no-new-privileges \
  --memory 128m --cpus 0.5 \
  -p 8080:8080 \
  nginxinc/nginx-unprivileged:alpine
sleep 2
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080     # 200
docker rm -f secure-nginx
