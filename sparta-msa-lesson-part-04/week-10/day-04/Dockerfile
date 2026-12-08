# Dockerfile : 로그를 계속 출력하는 테스트용 이미지
FROM ubuntu:24.04

# free 명령(procps) 설치 - ubuntu 기본 이미지에는 ps, free 같은 도구가 들어 있지 않다
RUN apt-get update && apt-get install -y --no-install-recommends procps \
    && rm -rf /var/lib/apt/lists/*

# 로그 생성 스크립트
COPY generate-logs.sh /
RUN chmod +x /generate-logs.sh

CMD ["/generate-logs.sh"]
