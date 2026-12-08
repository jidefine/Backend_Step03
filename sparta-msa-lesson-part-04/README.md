# 🚀 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 04** 교안의 예시 코드 저장소입니다.
> MSA(모니터링/분산 추적) · Docker · Kubernetes · ELK 실습 코드가 **주차·일차별 폴더**로 정리되어 있어, 교안 순서대로 따라가며 실습할 수 있습니다.

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![Kubernetes](https://img.shields.io/badge/Kubernetes-326CE5?logo=kubernetes&logoColor=white)
![Elasticsearch](https://img.shields.io/badge/Elasticsearch-8.13-005571?logo=elasticsearch&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-231F20?logo=apachekafka&logoColor=white)
![Prometheus](https://img.shields.io/badge/Prometheus-E6522C?logo=prometheus&logoColor=white)
![Grafana](https://img.shields.io/badge/Grafana-F46800?logo=grafana&logoColor=white)

---

## 📚 목차

- [주차별 구성](#-주차별-구성)
- [기술 스택](#-기술-스택)
- [프로젝트 구조](#-프로젝트-구조)
- [시작하기](#-시작하기)

---

## 🗓 주차별 구성

Part 04는 브랜치가 아닌 **`main` 브랜치의 폴더**로 주차·일차를 구분합니다. 각 일차 폴더의 예제는 교안의 실습 내용을 기준으로 구성되어 있습니다.

| 주차 | 주제 | Day 01 | Day 02 | Day 03 | Day 04 |
|:---:|---|:---:|:---:|:---:|:---:|
| **Week 09** | MSA 전환 · 이벤트 · 모니터링 | `week-09/day-01` | `week-09/day-02` | `week-09/day-03` | `week-09/day-04` |
| **Week 10** | Docker 기초 | `week-10/day-01` | `week-10/day-02` | `week-10/day-03` | `week-10/day-04` |
| **Week 11** | Kubernetes | `week-11/day-01` | `week-11/day-02` | `week-11/day-03` | `week-11/day-04` |
| **Week 12** | ELK Stack | `week-12/day-01` | `week-12/day-02` | `week-12/day-03` | `week-12/day-04` |

<details>
<summary><b>📖 주차별 상세 내용</b></summary>

#### Week 09 — MSA 전환 · 이벤트 · 모니터링 ([`week-09`](week-09))
- **Day 01** : 모놀리식(`ecommece-monolithic`) → User / Product / Order API 분리, Kafka Choreography Saga
- **Day 02** : DDD 전략·전술 설계, DDD 레이어드 아키텍처(`order-api-ddd`), Spring Cloud Eureka 서비스 디스커버리
- **Day 03** : Kafka 이벤트 시스템(Outbox, 재시도·DLT), 멱등키 설계, 멱등 컨슈머 (`order-api`)
- **Day 04** : Zipkin 분산 추적, Prometheus + Grafana 모니터링, OpenTelemetry Collector

#### Week 10 — Docker 기초 ([`week-10`](week-10))
- **Day 01** : 클라우드·컨테이너 개념, Docker 기본 명령, Spring Boot + MySQL(`ExamplePart4`) Docker Compose
- **Day 02** : Dockerfile 작성, 이미지 레이어·캐시(`layer-optimization`), 멀티 스테이지 빌드, dev/prod 프로필, 시멘틱 버저닝·Docker Hub·프라이빗 레지스트리(`ExamplePart4/scripts`)
- **Day 03** : Docker Network(`compose-network`), Volume·바인드 마운트·tmpfs, 백업/복원, 컨테이너 보안·리소스 제한 (`scripts`)
- **Day 04** : 로그 스트림·로그 로테이션, `docker stats`·`docker events`, 컨테이너 로그 · 디스크 사용량 모니터링 쉘 스크립트 (`scripts`)

#### Week 11 — Kubernetes ([`week-11`](week-11))
- **Day 01** : 오케스트레이션·아키텍처, Minikube 설치, 리소스 매니페스트 기초
- **Day 02** : Pod, Deployment (라벨·셀렉터, 자가 복구, 스케일링, 롤아웃·롤백)
- **Day 03** : Probe, Service(ClusterIP·NodePort·LoadBalancer), Ingress(minikube 애드온 / 매니페스트 설치), 무중단 배포(readinessProbe + preStop)
- **Day 04** : Volume (emptyDir, hostPath, NFS, PV/PVC, 동적 프로비저닝), StatefulSet (nginx, MySQL)

#### Week 12 — ELK Stack ([`week-12`](week-12))
- **Day 01** : 역색인·분석기, Elasticsearch 아키텍처(노드·샤드·레플리카), CRUD, 기본 검색 쿼리
- **Day 02** : 매핑, Bulk 적재(sales 샘플 1만 건 `sales_bulk.json`, 생성 스크립트 포함), 집계(Bucket·Metric·Pipeline), Kibana Discover·KQL·Lens·대시보드
- **Day 03** : ELK + Kafka 하나의 환경에서 Logstash 파이프라인 2개 (TCP·Kafka → `applog-*`, Spring Boot JSON 로그 파일 → `service-logs-*`), 인덱스 템플릿·ILM
- **Day 04** : E-commerce User Activity 로그 설계, GA4 이벤트, strict 인덱스 템플릿, EQL 퍼널, Logstash 연결 (Day 01 환경 사용)

</details>

```bash
# 원하는 주차·일차 폴더로 이동
cd week-09/day-01
```

---

## 🛠 기술 스택

| 분류 | 사용 기술 |
|---|---|
| **Language / Build** | Java 21, Gradle |
| **Framework** | Spring Boot 3.5 (일부 예제 4.0) |
| **Container** | Docker, Docker Compose |
| **Orchestration** | Kubernetes (Pod, Deployment, Service, Ingress, PV/PVC, StatefulSet), Minikube |
| **Logging** | Elasticsearch, Logstash, Kibana |
| **Messaging** | Apache Kafka |
| **Database / Cache** | MySQL 8.0, Redis |
| **Service Discovery** | Spring Cloud Netflix Eureka, Spring Cloud LoadBalancer |
| **Monitoring / Tracing** | Prometheus, Grafana, Micrometer Tracing, Zipkin |

---

## 📁 프로젝트 구조

```
sparta-msa-lesson-part-04
├── week-09                 # MSA 전환 · 이벤트 · 모니터링
│   └── day-01 ~ day-04
├── week-10                 # Docker 기초
│   ├── day-01              #   Nginx 이미지, Nginx + Redis compose, ExamplePart4 (Spring Boot + MySQL)
│   ├── day-02              #   mini-server, layer-optimization, ExamplePart4 (멀티 스테이지, scripts)
│   ├── day-03              #   scripts (네트워크·볼륨·백업·보안), compose-network
│   └── day-04              #   로그·디스크 모니터링 스크립트, scripts (로그 스트림·로테이션·stats)
├── week-11                 # Kubernetes
│   ├── day-01              #   my-resource.yaml
│   ├── day-02              #   Pod, Deployment 매니페스트
│   ├── day-03              #   service/, ingress/, 무중단 배포 deployment.yaml·service.yaml
│   └── day-04              #   volume/, statefulset/
└── week-12                 # ELK Stack
    ├── day-01              #   Elasticsearch + Kibana compose
    ├── day-02              #   sales 매핑·샘플 데이터·적재 스크립트
    ├── day-03              #   ELK + Kafka compose, python (Kafka Producer), spring-java-02 (JSON 로그), elk-app (Spring Boot 4 구조화 로그)
    └── day-04              #   User Activity 템플릿·샘플 이벤트·EQL 스크립트, Logstash 설정
```

---

## ▶️ 시작하기

### 1. 사전 준비

- **JDK 21**
- **Docker / Docker Compose**
- **Kubernetes 클러스터** (Week 11 기준 minikube, Docker 드라이버) + `kubectl`
- **Python 3** (Week 12 Day 03 Kafka Producer 예제)

### 2. 클론

```bash
git clone https://github.com/KDT-Java-5/sparta-msa-lesson-part-04.git
cd sparta-msa-lesson-part-04
```

### 3. 실행 예시

```bash
# Docker Compose 기반 예제
cd week-09/day-03/order-api
docker compose up --build

# Kubernetes 기반 예제 (minikube start 후)
cd week-11/day-02
kubectl apply -f namespace.yaml
kubectl apply -f nginx-deployment.yaml

# ELK 기반 예제
cd week-12/day-03
docker compose up --build -d

# Spring Boot 예제
cd week-12/day-03/spring-java-02
./gradlew bootRun
```

> 각 예제 폴더에 `README.md`가 있는 경우 해당 문서의 안내를 우선 참고하세요.

---

<div align="center">

**Happy Coding! 🎉**

</div>
