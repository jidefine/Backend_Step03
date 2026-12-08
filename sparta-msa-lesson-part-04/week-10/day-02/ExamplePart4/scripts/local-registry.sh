#!/bin/bash
# 교안 2일차 실습 "로컬 프라이빗 레지스트리 띄워 보기": 로컬에 프라이빗 레지스트리를 띄우고 push / pull 해 본다.
# 먼저 ./scripts/semver-tags.sh 로 spring-docker:1.0.1 이미지를 만들어 둔다.
# 사용법: ./scripts/local-registry.sh            (레지스트리 포트 5000)
#        REGISTRY_PORT=5050 ./scripts/local-registry.sh   (macOS 에서 5000 포트가 사용 중일 때)
set -e
PORT=${REGISTRY_PORT:-5000}
REGISTRY="localhost:${PORT}"

# 레지스트리 서버 실행
docker run -d -p "${PORT}:5000" --name registry registry:2
sleep 2

# 레지스트리 주소(localhost:5000)를 이미지 이름 앞에 붙여 태그
docker tag spring-docker:1.0.1 "${REGISTRY}/spring-docker:1.0.1"

# 푸시
docker push "${REGISTRY}/spring-docker:1.0.1"

# 레지스트리에 저장된 이미지 목록 확인 (Registry HTTP API)
curl -s "http://${REGISTRY}/v2/_catalog"; echo
curl -s "http://${REGISTRY}/v2/spring-docker/tags/list"; echo

# 로컬 이미지를 지우고 레지스트리에서 다시 받기
docker rmi "${REGISTRY}/spring-docker:1.0.1"
docker pull "${REGISTRY}/spring-docker:1.0.1"

# 정리 (registry 이미지는 /var/lib/registry 를 익명 볼륨으로 만들므로 -v 로 함께 지운다)
docker rmi "${REGISTRY}/spring-docker:1.0.1"
docker rm -f -v registry
