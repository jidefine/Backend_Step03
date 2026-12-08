# Week 12 - ELK Stack

| 일차 | 주제 | 실습 코드 |
|---|---|---|
| Day 01 | **Elasticsearch 기초**<br>검색 엔진과 역색인, 분석기(Analyzer), Elasticsearch 아키텍처(노드·샤드·레플리카), 클러스터 상태, CRUD, text vs keyword, match/term/bool 쿼리 | [`day-01`](day-01) |
| Day 02 | **매핑·집계와 Kibana**<br>매핑, Bulk 적재, 집계(Bucket·Metric·Pipeline), Kibana Data View·Discover·KQL·Lens·대시보드 | [`day-02`](day-02) |
| Day 03 | **로그 수집 파이프라인**<br>중앙 로그 수집, Logstash 파이프라인, Kafka 버퍼, Spring Boot 구조화 로그(logback JSON·MDC, `elk-app`: 설정만으로 JSON 로그), 인덱스 템플릿·ILM | [`day-03`](day-03) |
| Day 04 | **E-commerce 로그 설계**<br>E-commerce 로그 설계 원칙, User Activity 이벤트 모델링, GA4 자동 수집 이벤트, 정적 매핑(strict 템플릿), 퍼널 분석(집계·EQL sequence), Kibana 퍼널 차트, Logstash 연결 | [`day-04`](day-04) (`day-01` 환경 사용) |

## 사전 준비

- Docker Desktop (메모리 4GB 이상 권장), `docker compose` v2
- Java 21 (Day 03 Spring Boot 예제), Python 3.12 (Day 03 Kafka Producer 예제)
- Elastic Stack 이미지는 모두 **8.13.0** 으로 통일되어 있으며 amd64 / arm64(Apple Silicon)를 지원합니다.
- 실습용으로 보안 기능(`xpack.security`)을 끈 단일 노드 구성입니다. 운영 환경에서는 사용하지 않습니다.

## 실행 순서

```bash
# Day 01 ~ 02 : Elasticsearch + Kibana
cd week-12/day-01 && docker compose up -d
cd ../day-02 && ./setup-sales.sh        # sales 인덱스 매핑 + 샘플 10,000건 적재

# Day 03 : TCP·Kafka·Spring Boot 로그 파일 → Logstash → Elasticsearch
cd ../day-01 && docker compose down
cd ../day-03 && docker compose up --build -d
# Spring Boot 앱은 새 터미널에서 실행 (JDK 21): cd week-12/day-03/spring-java-02 && ./gradlew bootRun

# Day 04 : day-01 환경에서 User Activity 템플릿·샘플 이벤트·EQL 퍼널
docker compose down
cd ../day-01 && docker compose up -d
cd ../day-04 && ./user-activity.sh
```

> Day 01 과 Day 03 은 같은 포트(9200, 5601)를 사용하므로 다른 실습으로 넘어가기 전에 `docker compose down` 으로 이전 실습을 종료합니다.
