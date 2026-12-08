# ⚙️ 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 03** 강의에서 사용하는 Spring Boot 기반 예시 프로젝트입니다.
> 세션과 캐시, 트랜잭션과 동시성, 비동기와 외부 연동, AOP와 테스트까지 한 서비스에 차례로 쌓아갑니다.
> 주차·일차별 디렉토리로 나뉘어 있어, `main` 브랜치 하나에서 강의 진도에 맞춰 모든 단계의 코드를 볼 수 있습니다.

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2%20%7C%203.5-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.3-02303A?logo=gradle&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)

---

## 📚 목차

- [이 저장소에 대하여](#-이-저장소에-대하여)
- [디렉토리 구성](#-디렉토리-구성)
- [레포지토리 구조](#-레포지토리-구조)
- [시작하기](#️-시작하기)

---

## 📌 이 저장소에 대하여

Part 03은 **한 대의 서버를 제대로 굴리는 법**을 다룹니다. 세션과 캐시로 상태를 다루고,
트랜잭션과 락으로 동시성을 다루고, 비동기와 외부 연동으로 경계를 다루고,
마지막에 AOP · 테스트 · AI 도구로 코드를 다듬습니다.

| 주차 | 다루는 것 | 강의 문서 |
|---|---|---|
| **Week 5** | `HttpSession` 로그인 → Redis 세션 외부화 → 캐시 전략 4종 → Spring Security 세션 인증 | [`week-5/docs`](week-5/docs) |
| **Week 6** | JDBC 수동 트랜잭션부터 `@Transactional`까지, 격리 수준으로 보는 이상 현상, 비관적/낙관적 락 | [`week-6/docs`](week-6/docs) |
| **Week 7** | 작업 큐와 `@Async` 비동기 주문 처리, OpenFeign 외부 API 연동과 재시도, 예외별 롤백 규칙 | [`week-7/docs`](week-7/docs) |
| **Week 8** | AOP로 횡단 관심사 분리, 서비스 책임 분리 리팩터링, Mockito 단위 테스트, AI 에이전트로 기능 고도화 | [`week-8/docs`](week-8/docs) |

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-N`(일차별 완성 코드) 디렉토리로 구성됩니다.
**모든 일차 디렉토리는 각각 독립적으로 실행 가능한 전체 프로젝트**입니다. (`build.gradle`, `gradlew`, `src` 포함)
`week-5/original`이 Part 03의 출발점이고, 각 주차의 `original`은 직전 주차 마지막 날의 코드에서 이어집니다.
(`week-6/original`은 인증 코드가 단순화된 상태이고, Week 08은 별도 프로젝트입니다.)

| 주차 | 주제 | 시작 코드 | Day 1 | Day 2 | Day 3 | Day 4 |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| **Week 5** | 세션 · 캐시 · 인증 | [`week-5/original`](week-5/original) | [`week-5/day-1`](week-5/day-1) | [`week-5/day-2`](week-5/day-2) | [`week-5/day-3`](week-5/day-3) | [`week-5/day-4`](week-5/day-4) |
| **Week 6** | 트랜잭션 · 동시성 | [`week-6/original`](week-6/original) | [`week-6/day-1`](week-6/day-1) | — | [`week-6/day-3`](week-6/day-3) | [`week-6/day-4`](week-6/day-4) |
| **Week 7** | 비동기 · 외부 연동 | [`week-7/original`](week-7/original) | — | — | [`week-7/day-3`](week-7/day-3) | [`week-7/day-4`](week-7/day-4) |
| **Week 8** | AOP · 테스트 · AI 활용 | [`week-8/original`](week-8/original) | [`week-8/day-1`](week-8/day-1) | [`week-8/day-2`](week-8/day-2) | [`week-8/day-3`](week-8/day-3) | [`week-8/day-4`](week-8/day-4) |

> 코드 디렉토리가 없는 일차(`week-6/day-2`, `week-7/day-1`, `week-7/day-2`)는 강의 문서로만 진행합니다.

| 디렉토리 | 한 줄 요약 | 강의 문서 |
|---|---|---|
| `week-5/original` | 카테고리 · 상품 · 회원 CRUD가 갖춰진 시작 코드 | — |
| `week-5/day-1` | `HttpSession` 기반 로그인과 세션에 담는 응답 캐시 | [day-01.md](week-5/docs/day-01.md) |
| `week-5/day-2` | Redis 자료구조 실습과 세션 저장소 외부화 | [day-02.md](week-5/docs/day-02.md) |
| `week-5/day-3` | 캐시 전략 4종 — Cache-Aside · Write-Through · Write-Back · Write-Around | [day-03.md](week-5/docs/day-03.md) |
| `week-5/day-4` | Spring Security 세션 인증, BCrypt, 동시 세션 제한 | [day-04.md](week-5/docs/day-04.md) |
| `week-6/original` | Week 06 시작 코드 — Week 05 Day 04 기반, 인증 코드 단순화 (Role · 관리자 가입 제외) | — |
| `week-6/day-1` | JDBC 수동 트랜잭션 → `PlatformTransactionManager` → `@Transactional` | [day-01.md](week-6/docs/day-01.md) |
| `week-6/day-3` | 격리 수준 — Dirty Read · Non-Repeatable Read · Phantom Read 재현과 방지 | [day-03.md](week-6/docs/day-03.md) |
| `week-6/day-4` | 비관적 락과 낙관적 락(`@Version`)으로 재고 동시성 제어 | [day-04.md](week-6/docs/day-04.md) |
| `week-7/original` | Week 07 시작 코드 — Week 06 Day 04 완성본과 동일 | — |
| `week-7/day-3` | 주문 도메인과 작업 큐 — `@Async` · `REQUIRES_NEW` · 상태 전이 | [day-03.md](week-7/docs/day-03.md) |
| `week-7/day-4` | OpenFeign 외부 연동, 재시도, 체크/언체크 예외와 롤백 규칙 | [day-04.md](week-7/docs/day-04.md) |
| `week-8/original` | Week 08 시작 코드 (별도 프로젝트 · 아래 안내 참고) | — |
| `week-8/day-1` | AOP — 포인트컷 표현식과 `@Before` · `@Around` · `@AfterThrowing` | [day-01.md](week-8/docs/day-01.md) |
| `week-8/day-2` | 주문 서비스 책임 분리 리팩터링 | [day-02.md](week-8/docs/day-02.md) |
| `week-8/day-3` | Mockito 단위 테스트 — `@Mock` · `@InjectMocks` · `verify` | [day-03.md](week-8/docs/day-03.md) |
| `week-8/day-4` | AI 코딩 에이전트로 기능 고도화 (캐시 · 검색 · 결제 연동) | [day-04.md](week-8/docs/day-04.md) |

> ⚠️ **Week 08은 별도 프로젝트입니다.** Week 05~07은 `com.sparta.msa.example_part_3` 패키지의
> Spring Boot 3.2 프로젝트이고, Week 08 디렉토리들은 `com.sparta.bootcamp.msa_example` 패키지의
> Spring Boot 3.5 프로젝트입니다. 두 계열은 서로 다른 프로젝트이므로 비교하지 마세요.

```bash
# 이전 단계와 비교
git diff --no-index week-5/original week-5/day-1
```

---

## 📁 레포지토리 구조

```
sparta-msa-lesson-part-03
├── README.md
├── week-5
│   ├── docs                 # Week 05 강의 문서 (day-01.md ~ day-04.md)
│   ├── original             # 독립 Spring Boot 프로젝트 (build.gradle, gradlew, src …)
│   ├── day-1
│   ├── day-2
│   ├── day-3
│   └── day-4
├── week-6
│   ├── docs
│   ├── original
│   ├── day-1
│   ├── day-3
│   └── day-4
├── week-7
│   ├── docs
│   ├── original
│   ├── day-3
│   └── day-4
└── week-8
    ├── docs
    ├── original
    ├── day-1
    ├── day-2
    ├── day-3
    └── day-4
```

---

## ▶️ 시작하기

### 1. 사전 준비

| 필요 항목 | 사용 디렉토리 |
|---|---|
| **JDK 21** | 전체 |
| **MySQL 8** | 전체 (`localhost:3306`, DB `sparta`, `root` / `root`) |
| **Redis** | `week-5/day-2` ~ `week-7/day-4` (`localhost:6379`) |

```bash
# Docker로 MySQL · Redis 실행 (선택)
docker run -d --name sparta-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=sparta \
  -p 3306:3306 mysql:8

docker run -d --name sparta-redis -p 6379:6379 redis
```

> `week-8/day-4`는 DB 접속 정보를 환경 변수로 받습니다. 실행 전에 `DB_USERNAME`, `DB_PASSWORD`를 설정하세요.
> (자세한 내용은 [`week-8/day-4`](week-8/day-4) README 참고)

### 2. IDE에서 열기

IntelliJ에서 `week-5/day-1`처럼 **원하는 일차 디렉토리를 프로젝트로 열어** 사용합니다.

### 3. 특정 일차 실행

```bash
git clone https://github.com/KDT-Java-5/sparta-msa-lesson-part-03.git
cd sparta-msa-lesson-part-03/week-5/day-1

./gradlew bootRun
```

| 주소 | 설명 |
|---|---|
| http://localhost:8080 | 애플리케이션 |
| http://localhost:8080/swagger-ui/index.html | Swagger UI |

---

<div align="center">

**Happy Coding! 🎉**

</div>
