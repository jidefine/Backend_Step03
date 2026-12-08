# Week 12 Day 03 - ELK + Kafka 로그 수집 파이프라인

Docker Compose 로 Elasticsearch, Logstash, Kibana(ELK)와 Kafka 를 함께 실행합니다.
Logstash 는 파이프라인 2개를 동시에 실행합니다. (`logstash/config/pipelines.yml`)

```
[nc]          ──TCP 5001──────────────────────▶ ┐
[python]      ──▶ [Kafka: user-activity] ─────▶ ├ [Logstash: applog]       ──▶ applog-tcp-*, applog-kafka-*  ┐
[Spring Boot] ──▶ spring-java-02/logs/*.log ──▶ └ [Logstash: service-logs] ──▶ service-logs-<application>-*  ┴▶ [Elasticsearch] ◀── [Kibana]
```

| 서비스 | 주소 | 설명 |
|---|---|---|
| Elasticsearch | http://localhost:9200 | 저장·검색 엔진 |
| Kibana | http://localhost:5601 | 시각화 |
| Logstash | tcp://localhost:5001, http://localhost:9600 | 로그 수집 파이프라인 (`logstash/pipeline/applog.conf`, `logstash/pipeline/logstash.conf`) |
| Kafka | localhost:9092 | 로그 버퍼 (토픽 `user-activity`) |

| 교안 | 파일 |
|---|---|
| ELK + Kafka 구성, TCP·Kafka 파이프라인 (applog.conf), 실습의 TCP 로 로그 보내기 | [`examples/README.md`](examples/README.md), `logstash/pipeline/applog.conf` |
| 실습의 Kafka 로 사용자 활동 로그 보내기, Elasticsearch 를 멈췄을 때 | [`python/README.md`](python/README.md), `python/kafka-python.py` |
| Spring Boot 구조화 로그, Logstash file input, 실습의 Spring Boot 로그 보내기 | `spring-java-02`, `logstash/pipeline/logstash.conf` |
| 의존성과 logback 설정의 Spring Boot 3.4+ 설정만으로 JSON 로그 (참고) | [`elk-app`](elk-app) |
| 로그 인덱스 관리 (날짜별 인덱스, 인덱스 템플릿, ILM), 실습의 인덱스 템플릿 적용 확인 | 교안의 curl 명령 |
| Logstash 성능 튜닝 | `logstash/config/logstash.yml`, `docker-compose.yml` 의 `LS_JAVA_OPTS` |

## 실행

```shell
cd week-12/day-03

# 1. 이미지 빌드 및 실행 (처음에는 이미지 다운로드로 몇 분 걸림)
docker compose up --build -d

# 2. 상태 확인 (모두 running / healthy 가 될 때까지 1~2분)
docker compose ps

# 3. 로그 확인 (Logstash 는 "Pipelines running" 에 applog, service-logs 가 보이면 준비 완료)
docker compose logs -f logstash
```

> 1일차(`week-12/day-01`)와 같은 포트(9200, 5601)를 사용하므로 1일차 환경은 먼저 `docker compose down` 으로 종료합니다.

## 로그 보내기

### TCP / Kafka

- TCP: [`examples/README.md`](examples/README.md)
- Kafka: [`python/README.md`](python/README.md)

### Spring Boot JSON 로그 파일

앱이 남긴 JSON 로그 파일(`spring-java-02/logs/application.log`)을 Logstash 의 file input 이 읽습니다. (`/log` 로 bind mount)

```shell
# Spring Boot 앱 실행 (새 터미널, JDK 21)
cd week-12/day-03/spring-java-02
./gradlew bootRun

# 로그 만들기 (새 터미널)
curl http://localhost:8080/api/logs-test
curl -H "X-Request-Id: demo-001" http://localhost:8080/api/logs-test/users/7
curl http://localhost:8080/api/logs-test/warn
curl http://localhost:8080/api/logs-test/error          # stack_trace 포함 ERROR 로그
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" \
  -d '{"userId":"user_001","sessionId":"s1","eventType":"add_to_cart","productId":"1001","price":35000}'

# 파일과 Elasticsearch 확인 (week-12/day-03 폴더에서)
tail -n 2 spring-java-02/logs/application.log
curl "http://localhost:9200/_cat/indices/service-logs-*?v"
curl "http://localhost:9200/service-logs-*/_search?q=request_id:demo-001&pretty"
```

## 확인

```shell
curl "http://localhost:9200/_cat/indices?v"     # applog-tcp-*, applog-kafka-*, service-logs-java-02-* 인덱스
curl "http://localhost:9200/service-logs-*/_search?q=level:ERROR&pretty"
open http://localhost:5601                       # Kibana → Discover 에서 Data View(applog-*, service-logs-*) 생성 후 조회
```

## 컨테이너 접속 / 종료

```shell
docker compose exec logstash bash

docker compose down          # 컨테이너 삭제 (Elasticsearch 데이터 볼륨은 유지)
docker compose down -v       # 데이터 볼륨까지 삭제
```

> Linux 에서 Elasticsearch 가 `max virtual memory areas vm.max_map_count [65530] is too low` 로 종료되면
> `sudo sysctl -w vm.max_map_count=262144` 를 실행합니다. (Docker Desktop 은 설정 불필요)
