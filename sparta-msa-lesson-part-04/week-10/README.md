# Week 10 - Docker 기초

| 일차 | 주제 | 실습 코드 |
|---|---|---|
| Day 01 | **클라우드와 Docker 기초**<br>클라우드 개념·서비스 모델·형태, 도입 사례, 퍼블릭 클라우드 시장, 배포 방식의 변화(VM vs 컨테이너), Docker 아키텍처와 기본 명령어, Docker Compose, **실습: Docker 기본 명령과 Compose로 Spring Boot + MySQL 실행하기** | [`day-01`](day-01) |
| Day 02 | **Dockerfile과 이미지 레지스트리**<br>이미지 레이어와 `.dockerignore`, Dockerfile 작성, 이미지 최적화(레이어 캐시·멀티 스테이지), 환경별 설정과 이미지 버전 관리, Docker Hub·프라이빗 레지스트리, **실습: 이미지를 만들어 레지스트리에 배포하기** | [`day-02`](day-02) |
| Day 03 | **Docker 네트워크·볼륨과 보안**<br>네트워크 드라이버(bridge·host·none·overlay·macvlan), 볼륨·바인드 마운트·tmpfs, 컨테이너 보안과 리소스 제한, **실습: 네트워크·볼륨·보안 옵션 적용과 볼륨 백업·복원** | [`day-03`](day-03) |
| Day 04 | **컨테이너 로그와 리소스 모니터링**<br>로그 드라이버, stdout·stderr 스트림과 `docker logs`, 로그 로테이션, `docker stats`·`docker events`, 디스크 사용량과 정리, **실습: 쉘 스크립트로 로그·디스크 사용량 모니터링 만들기** | [`day-04`](day-04) |

## 사전 준비

- Docker Desktop (Windows / Mac) 또는 Docker Engine (Linux), `docker compose` v2
- JDK 21 (Spring Boot 예제를 로컬에서 빌드할 때)
