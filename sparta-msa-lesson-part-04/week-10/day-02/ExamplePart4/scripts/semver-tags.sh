#!/bin/bash
# 교안 2일차 실습 "시멘틱 버전 태그 붙이기"
# 사용법: cd week-10/day-02/ExamplePart4 && ./scripts/semver-tags.sh
set -e
cd "$(dirname "$0")/.."

# 1.0.0 버전으로 빌드
docker build -t spring-docker:1.0.0 .

# 버그 수정 후 1.0.1 로 빌드하면서 1.0, latest 태그도 함께 갱신
docker build -t spring-docker:1.0.1 -t spring-docker:1.0 -t spring-docker:latest .

# 이미 있는 이미지에 태그 추가 (이미지 ID 가 같다. 복사가 아니라 이름표만 하나 더 붙음)
docker tag spring-docker:1.0.1 spring-docker:stable
docker images spring-docker
