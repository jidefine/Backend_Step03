# ⚙️ 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 03** 강의에서 사용하는 Spring Boot 기반 예시 프로젝트입니다.
> 세션과 캐시, 트랜잭션과 동시성, 비동기와 외부 연동, AOP와 테스트까지 한 서비스에 차례로 쌓아갑니다.
> 주차·일차별 디렉토리로 나뉘어 있어, 강의 진도에 맞춰 코드를 따라가며 학습할 수 있습니다.

> 📍 **현재 디렉토리: `week-7/day-3`** · 📖 강의 문서: [`week-7/docs/day-03.md`](../docs/day-03.md)

![Path](https://img.shields.io/badge/path-week--7%2Fday--3-FF6F00)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.11-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?logo=springsecurity&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.3-02303A?logo=gradle&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)

---

## 📚 목차

- [Week 07 · Day 03 학습 내용](#-week-07--day-03-학습-내용)
- [디렉토리 구성](#-디렉토리-구성)
- [기술 스택](#-기술-스택)
- [프로젝트 구조](#-프로젝트-구조)
- [시작하기](#️-시작하기)

---

## 📌 Week 07 · Day 03 학습 내용

> **주문과 작업 큐** — 주문 처리를 요청 스레드에서 떼어내고, 진행 상태를 DB에 남깁니다.
> 비동기로 넘기는 순간 트랜잭션 경계가 어떻게 달라지는지가 핵심입니다.

| 주제 | 내용 | 관련 파일 |
|---|---|---|
| **주문 도메인** | `Order` · `OrderProduct` 엔티티, 재고 확인 → 차감 → 총액 계산 | `domain/order/entity/**`, `domain/order/service/OrderProcessService.java` |
| **작업 큐** | `TaskQueue` 엔티티로 `PENDING` → `PROCESSING` → `COMPLETED` 상태 전이 추적 | `domain/task/entity/TaskQueue.java`, `service/TaskQueueService.java` |
| **비동기 처리** | `@Async` + `@Transactional(REQUIRES_NEW)`로 요청 스레드와 분리된 새 트랜잭션에서 실행 | `OrderProcessService.orderProcess` |
| **중복 처리 방지** | `findByIdForUpdate`로 큐 행을 비관적 락으로 잡고 하나의 워커만 처리 | `TaskQueueService.processQueueById` |
| **콜백 패턴** | `Consumer<TaskQueue>`를 받아 상태 전이는 큐 서비스가, 실제 작업은 호출자가 담당 | 〃 |
| **즉시 반영** | `flush()`로 상태 변경을 커밋 전에 DB에 밀어 넣어 다른 트랜잭션이 볼 수 있게 하기 | `TaskQueueService.updateStatus` |
| **커밋과 롤백** | 정상 종료 시 커밋, 예외 발생 시 전체 롤백 — `PlatformTransactionManager` 수동 제어와 `@Transactional` 선언적 제어 비교 | `domain/product/service/ProductTransactionService.java` |
| **스키마** | `orders` · `order_products` · `task_queue` 테이블 생성 | `resources/db/migration/V3__create_table_purchase.sql` |

### ✅ 체크포인트

- [ ] `POST /api/purchases` 호출 후 `task_queue` 테이블의 상태가 바뀌는 것을 확인했다
- [ ] `REQUIRES_NEW`가 왜 필요한지 — 호출한 쪽 트랜잭션이 이미 끝났을 수 있다는 점을 설명할 수 있다
- [ ] 비동기 메서드 안에서 터진 예외가 호출자에게 전달되지 않는다는 것을 확인했다
- [ ] 워커를 여러 개 띄웠을 때 같은 큐를 중복 처리하지 않는 이유를 설명할 수 있다
- [ ] 재고 차감이 실패하면 큐 상태가 어떻게 남는지 확인하고, 개선안을 말할 수 있다
- [ ] 재고 부족 예외로 롤백될 때, 이미 호출된 외부 시스템(알림·결제 등)은 되돌려지지 않는다는 점을 설명할 수 있다

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-N`(일차별 완성 코드) 디렉토리로 구성됩니다.
`week-5/original`이 Part 03의 출발점이고, 각 주차의 `original`은 직전 주차 마지막 날의 코드에서 이어집니다. (`week-6/original`은 인증 코드가 단순화된 상태이고, Week 08은 별도 프로젝트입니다.)

| 주차 | 주제 | 시작 코드 | Day 1 | Day 2 | Day 3 | Day 4 |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| **Week 5** | 세션 · 캐시 · 인증 | `week-5/original` | `week-5/day-1` | `week-5/day-2` | `week-5/day-3` | `week-5/day-4` |
| **Week 6** | 트랜잭션 · 동시성 | `week-6/original` | `week-6/day-1` | — | `week-6/day-3` | `week-6/day-4` |
| **Week 7** | 비동기 · 외부 연동 | `week-7/original` | — | — | **`week-7/day-3`** 👈 | `week-7/day-4` |
| **Week 8** | AOP · 테스트 · AI 활용 | `week-8/original` | `week-8/day-1` | `week-8/day-2` | `week-8/day-3` | `week-8/day-4` |

| 디렉토리 | 한 줄 요약 |
|---|---|
| `week-5/original` | 카테고리 · 상품 · 회원 CRUD가 갖춰진 시작 코드 |
| `week-5/day-1` | `HttpSession` 기반 로그인과 세션에 담는 응답 캐시 |
| `week-5/day-2` | Redis 자료구조 실습과 세션 저장소 외부화 |
| `week-5/day-3` | 캐시 전략 4종 — Cache-Aside · Write-Through · Write-Back · Write-Around |
| `week-5/day-4` | Spring Security 세션 인증, BCrypt, 동시 세션 제한 |
| `week-6/original` | Week 06 시작 코드 — Week 05 Day 04 기반, 인증 코드 단순화 (Role · 관리자 가입 제외) |
| `week-6/day-1` | JDBC 수동 트랜잭션 → `PlatformTransactionManager` → `@Transactional` |
| `week-6/day-3` | 격리 수준 — Dirty Read · Non-Repeatable Read · Phantom Read 재현과 방지 |
| `week-6/day-4` | 비관적 락과 낙관적 락(`@Version`)으로 재고 동시성 제어 |
| `week-7/original` | Week 07 시작 코드 — Week 06 Day 04 완성본과 동일 |
| **`week-7/day-3`** 👈 | 주문 도메인과 작업 큐 — `@Async` · `REQUIRES_NEW` · 상태 전이 |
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
cd ../../week-7/day-3

# 이전 단계와 비교해서 무엇이 추가됐는지 확인 (레포 루트에서 실행)
git diff --no-index week-7/original week-7/day-3
```

---

## 🛠 기술 스택

| 분류 | 사용 기술 |
|---|---|
| **Language / Build** | Java 21, Gradle 8.14.3 |
| **Framework** | Spring Boot 3.2.11, Spring Cloud 2023.0.2 |
| **Security** | Spring Security (세션 인증), BCrypt |
| **Web Server** | Undertow (Tomcat 대체) |
| **Persistence** | Spring Data JPA, QueryDSL 5.0, Flyway |
| **Database** | MySQL 8 |
| **Cache / Session** | Redis, Spring Session Data Redis |
| **Communication** | Spring Cloud OpenFeign, Spring Retry |
| **Validation** | Spring Validation (Hibernate Validator) |
| **Mapping** | MapStruct 1.5, Lombok |
| **API Docs** | springdoc-openapi (Swagger UI) |
| **Test** | JUnit 5, Spring Boot Test |

---

## 📁 프로젝트 구조

```
src/main
├── java/com/sparta/msa/example_part_3
│   ├── domain
│   │   ├── order                                       ✨ NEW
│   │   │   ├── controller/OrderController.java
│   │   │   ├── dto                                     # OrderRequest · OrderProductRequest/Response
│   │   │   ├── entity                                  # Order · OrderProduct
│   │   │   ├── repository                              # OrderRepository · OrderProductRepository
│   │   │   └── service
│   │   │       ├── OrderService.java                   # 흐름 조율
│   │   │       ├── OrderProcessService.java            # @Async + REQUIRES_NEW 주문 처리
│   │   │       └── OrderInfoService.java
│   │   └── task                                        ✨ NEW
│   │       ├── entity/TaskQueue.java                   # PENDING → PROCESSING → COMPLETED
│   │       ├── repository/TaskQueueRepository.java     # findByIdForUpdate (비관적 락)
│   │       └── service/TaskQueueService.java
│   └── global
│       ├── enums                                       ✨ NEW  # OrderStatus · TaskStatus · TaskType
│       └── exception/DomainExceptionCode.java          📝 UPDATED
└── resources/db/migration
    └── V3__create_table_purchase.sql                   ✨ NEW  # orders · order_products · task_queue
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
cd sparta-msa-lesson-part-03/week-7/day-3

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
| `POST` | `/api/purchases` | 주문 생성 (작업 큐 경유) |
| `PATCH` | `/api/products/{productId}/decrease` | 락을 걸고 재고 차감 |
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
