#!/bin/bash
# 교안 2일차 실습 "Docker Hub에 이미지 올리기": Docker Hub 에 이미지 올리고 다시 받아 실행한다.
# 먼저 docker login 으로 로그인하고, ./scripts/semver-tags.sh 로 spring-docker:1.0.1 을 만들어 둔다.
# 사용법: ./scripts/docker-hub-push.sh <Docker Hub ID>
set -e
MYID=$1
if [ -z "$MYID" ]; then
    echo "사용법: $0 <Docker Hub ID>"
    exit 1
fi

# 레지스트리 규칙(계정/이미지:태그)에 맞게 태그 붙이기
docker tag spring-docker:1.0.1 "$MYID/spring-docker:1.0.1"

# 푸시 (이미 있는 베이스 이미지 레이어는 Layer already exists 로 건너뛴다)
docker push "$MYID/spring-docker:1.0.1"

# 로컬 태그를 지우고 Docker Hub 에서 다시 받아 실행
docker rmi "$MYID/spring-docker:1.0.1"
docker pull "$MYID/spring-docker:1.0.1"
docker run -d -p 8000:8080 --name from-hub "$MYID/spring-docker:1.0.1"
sleep 10
curl -s http://localhost:8000; echo
docker rm -f from-hub

# Apple Silicon 에서 빌드한 이미지를 x86 서버에서도 실행하려면 멀티 플랫폼으로 빌드해 푸시한다.
#   docker buildx build --platform linux/amd64,linux/arm64 -t "$MYID/spring-docker:1.0.1" --push .
