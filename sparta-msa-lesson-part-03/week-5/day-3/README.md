# ⚙️ 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 03** 강의에서 사용하는 Spring Boot 기반 예시 프로젝트입니다.
> 세션과 캐시, 트랜잭션과 동시성, 비동기와 외부 연동, AOP와 테스트까지 한 서비스에 차례로 쌓아갑니다.
> 주차·일차별 디렉토리로 나뉘어 있어, 강의 진도에 맞춰 코드를 따라가며 학습할 수 있습니다.

> 📍 **현재 디렉토리: `week-5/day-3`** · 📖 강의 문서: [`week-5/docs/day-03.md`](../docs/day-03.md)

![Path](https://img.shields.io/badge/path-week--5%2Fday--3-FF6F00)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.11-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.3-02303A?logo=gradle&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)

---

## 📚 목차

- [Week 05 · Day 03 학습 내용](#-week-05--day-03-학습-내용)
- [디렉토리 구성](#-디렉토리-구성)
- [기술 스택](#-기술-스택)
- [프로젝트 구조](#-프로젝트-구조)
- [시작하기](#️-시작하기)

---

## 📌 Week 05 · Day 03 학습 내용

> **캐시 전략** — 캐시는 "어디서 읽고 언제 쓰느냐"의 문제입니다. 네 가지 전략을
> 같은 카테고리 조회 기능에 차례로 적용해보며 장단점을 비교합니다.

| 주제 | 내용 | 관련 파일 |
|---|---|---|
| **Cache-Aside** | 캐시 조회 → 미스면 DB 조회 → 캐시에 채우기. TTL 1시간 | `CategoryService.findAllForCacheAside` |
| **Write-Through** | DB에 쓰고 곧바로 캐시도 갱신 — 정합성은 좋지만 쓰기가 느려짐 | `CategoryService.saveWriteThrough` |
| **Write-Back** | 캐시에 먼저 쓰고 DB 저장은 비동기로 — 빠르지만 유실 위험 | `CategoryService.saveWriteBack` |
| **비동기 처리** | `@EnableAsync` + `@Async` + `@Transactional(REQUIRES_NEW)`로 별도 트랜잭션에서 저장 | `ExamplePart3Application.java`, `CategoryService.saveToDatabaseAsync` |
| **RedisTemplate** | `opsForValue().set(key, value, 1, TimeUnit.HOURS)`로 TTL과 함께 저장 | `CategoryService` |
| **패턴 비교 테스트** | 네 패턴을 각각 호출해 캐시 히트/미스와 DB 반영 시점을 관찰 | `test/.../cache/CachePatternTest.java` |

### ✅ 체크포인트

- [ ] 같은 요청을 두 번 보내 `Cache Miss` → `Cache Hit` 로그가 찍히는 것을 확인했다
- [ ] 네 전략을 읽기 성능 · 쓰기 성능 · 정합성 · 유실 위험 기준으로 비교할 수 있다
- [ ] Write-Back에서 서버가 죽으면 무엇을 잃는지 설명할 수 있다
- [ ] TTL을 두는 이유와, TTL이 너무 길 때/짧을 때 생기는 문제를 말할 수 있다
- [ ] `@Async` 메서드를 같은 클래스 안에서 호출하면 비동기로 동작하지 않는 이유를 설명할 수 있다

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-N`(일차별 완성 코드) 디렉토리로 구성됩니다.
`week-5/original`이 Part 03의 출발점이고, 각 주차의 `original`은 직전 주차 마지막 날의 코드에서 이어집니다. (`week-6/original`은 인증 코드가 단순화된 상태이고, Week 08은 별도 프로젝트입니다.)

| 주차 | 주제 | 시작 코드 | Day 1 | Day 2 | Day 3 | Day 4 |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| **Week 5** | 세션 · 캐시 · 인증 | `week-5/original` | `week-5/day-1` | `week-5/day-2` | **`week-5/day-3`** 👈 | `week-5/day-4` |
| **Week 6** | 트랜잭션 · 동시성 | `week-6/original` | `week-6/day-1` | — | `week-6/day-3` | `week-6/day-4` |
| **Week 7** | 비동기 · 외부 연동 | `week-7/original` | — | — | `week-7/day-3` | `week-7/day-4` |
| **Week 8** | AOP · 테스트 · AI 활용 | `week-8/original` | `week-8/day-1` | `week-8/day-2` | `week-8/day-3` | `week-8/day-4` |

| 디렉토리 | 한 줄 요약 |
|---|---|
| `week-5/original` | 카테고리 · 상품 · 회원 CRUD가 갖춰진 시작 코드 |
| `week-5/day-1` | `HttpSession` 기반 로그인과 세션에 담는 응답 캐시 |
| `week-5/day-2` | Redis 자료구조 실습과 세션 저장소 외부화 |
| **`week-5/day-3`** 👈 | 캐시 전략 4종 — Cache-Aside · Write-Through · Write-Back · Write-Around |
| `week-5/day-4` | Spring Security 세션 인증, BCrypt, 동시 세션 제한 |
| `week-6/original` | Week 06 시작 코드 — Week 05 Day 04 기반, 인증 코드 단순화 (Role · 관리자 가입 제외) |
| `week-6/day-1` | JDBC 수동 트랜잭션 → `PlatformTransactionManager` → `@Transactional` |
| `week-6/day-3` | 격리 수준 — Dirty Read · Non-Repeatable Read · Phantom Read 재현과 방지 |
| `week-6/day-4` | 비관적 락과 낙관적 락(`@Version`)으로 재고 동시성 제어 |
| `week-7/original` | Week 07 시작 코드 — Week 06 Day 04 완성본과 동일 |
| `week-7/day-3` | 주문 도메인과 작업 큐 — `@Async` · `REQUIRES_NEW` · 상태 전이 |
| `week-7/day-4` | OpenFeign 외부 연동, 재시도, 체크/언체크 예외와 롤백 규칙 |
| `week-8/original` | Week 08 시작 코드 (별도 프로젝트 · 아래 안내 참고) |
| `week-8/day-1` | AOP — 포인트컷 표현식과 `@Before` · `@Around` · `@AfterThrowing` |
| `week-8/day-2` | 주문 서비스 책임 분리 리팩터링 |
| `week-8/day-3` | Mockito 단위 테스트 — `@Mock` · `@InjectMocks` · `verify` |
| `week-8/day-4` | AI 코딩 에이전트로 기능 고도화 (캐시 · 검색 · 결제 연동) |

> ⚠️ **Week 08은 별도 프로젝트입니다.** Week 05~07은 `com.sparta.msa.example_part_3` 패키지의
> Spring Boot 3.2 프로젝트이고, Week 08 디렉토리들은 `com.sparta.bootcamp.msa_example` 패키지의
> Spring Boot 3.5 프로젝트입니다. 두 계열은 서로 다른 프로젝트이므로 비교하지 마세요.

```bash
# 원하는 강의 단계의 디렉토리로 이동
cd ../../week-5/day-3

# 이전 단계와 비교해서 무엇이 추가됐는지 확인 (레포 루트에서 실행)
git diff --no-index week-5/day-2 week-5/day-3
```

---

## 🛠 기술 스택

| 분류 | 사용 기술 |
|---|---|
| **Language / Build** | Java 21, Gradle 8.14.3 |
| **Framework** | Spring Boot 3.2.11, Spring Cloud 2023.0.2 |
| **Web Server** | Undertow (Tomcat 대체) |
| **Persistence** | Spring Data JPA, QueryDSL 5.0, Flyway |
| **Database** | MySQL 8 |
| **Cache / Session** | Redis, Spring Session Data Redis |
| **Communication** | Spring Cloud OpenFeign, Spring Retry |
| **Validation** | Spring Validation (Hibernate Validator) |
| **Mapping** | MapStruct 1.5, Lombok |
| **API Docs** | springdoc-openapi (Swagger UI) |
| **Monitoring** | Spring Boot Actuator |
| **Test** | JUnit 5, Spring Boot Test |

---

## 📁 프로젝트 구조

```
src
├── main/java/com/sparta/msa/example_part_3
│   ├── ExamplePart3Application.java                    📝 UPDATED (@EnableAsync)
│   └── domain/category
│       ├── controller/CategoryController.java          📝 UPDATED
│       └── service/CategoryService.java                📝 UPDATED  # 캐시 전략 4종
└── test/java/com/sparta/msa/example_part_3
    └── cache
        └── CachePatternTest.java                       ✨ NEW  # 전략별 동작 비교
```

---

## ▶️ 시작하기

### 1. 사전 준비

- **JDK 21**
- **MySQL 8** — `localhost:3306`에 `sparta` 데이터베이스 생성
- **Redis** — `localhost:6379` (인증 없음)

| 항목 | 값 |
|---|---|
| MySQL URL | `jdbc:mysql://localhost:3306/sparta` |
| MySQL 계정 | `root` / `root` |
| Redis | `localhost:6379` |

```bash
# Docker로 MySQL · Redis 실행 (선택)
docker run -d --name sparta-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=sparta \
  -p 3306:3306 mysql:8

docker run -d --name sparta-redis -p 6379:6379 redis

# Redis가 떴는지 확인
docker exec -it sparta-redis redis-cli ping   # PONG
```

### 2. 클론 및 빌드

```bash
git clone https://github.com/KDT-Java-5/sparta-msa-lesson-part-03.git
cd sparta-msa-lesson-part-03/week-5/day-3

./gradlew build
```

### 3. 실행

```bash
./gradlew bootRun
```

| 주소 | 설명 |
|---|---|
| http://localhost:8080 | 애플리케이션 |
| http://localhost:8080/api/swagger-ui.html | Swagger UI |

### 🔗 API 목록

| Method | URL | 설명 |
|:---:|---|---|
| `POST` | `/api/auth/register` | 회원가입 |
| `POST` | `/api/auth/login` | 로그인 (세션 발급) |
| `GET` | `/api/auth/status` | 로그인 상태 확인 |
| `GET` | `/api/auth/logout` | 로그아웃 (세션 무효화) |
| `GET` | `/api/categories/caches` | 세션에 캐싱된 카테고리 트리 조회 |
| `GET` | `/api/categories` | 카테고리 트리 조회 |
| `POST` | `/api/categories` | 카테고리 등록 (201 Created) |
| `PUT` | `/api/categories/{categoryId}` | 카테고리 수정 |
| `DELETE` | `/api/categories/{categoryId}` | 카테고리 삭제 |
| `GET` | `/api/products` | 상품 목록 조회 (페이지네이션) |
| `POST` | `/api/products` | 상품 등록 (201 Created) |
| `PUT` | `/api/products/{productId}` | 상품 수정 |
| `DELETE` | `/api/products/{productId}` | 상품 삭제 |

### 4. 테스트

```bash
./gradlew test
```

---

<div align="center">

**Happy Coding! 🎉**

</div>
