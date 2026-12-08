# ⚙️ 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 03** 강의에서 사용하는 Spring Boot 기반 예시 프로젝트입니다.
> 세션과 캐시, 트랜잭션과 동시성, 비동기와 외부 연동, AOP와 테스트까지 한 서비스에 차례로 쌓아갑니다.
> 주차·일차별 디렉토리로 나뉘어 있어, 강의 진도에 맞춰 코드를 따라가며 학습할 수 있습니다.

> 📍 **현재 디렉토리: `week-7/day-4`** · 📖 강의 문서: [`week-7/docs/day-04.md`](../docs/day-04.md)

![Path](https://img.shields.io/badge/path-week--7%2Fday--4-FF6F00)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.11-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?logo=springsecurity&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.3-02303A?logo=gradle&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)

---

## 📚 목차

- [Week 07 · Day 04 학습 내용](#-week-07--day-04-학습-내용)
- [디렉토리 구성](#-디렉토리-구성)
- [기술 스택](#-기술-스택)
- [프로젝트 구조](#-프로젝트-구조)
- [시작하기](#️-시작하기)

---

## 📌 Week 07 · Day 04 학습 내용

> **외부 연동과 예외 설계** — 내 서버 바깥은 언제든 느려지거나 실패합니다.
> 선언적 HTTP 클라이언트로 붙이고, 재시도를 걸고, 예외 종류에 따라 롤백 규칙을 정합니다.

| 주제 | 내용 | 관련 파일 |
|---|---|---|
| **OpenFeign** | 인터페이스 선언만으로 HTTP 클라이언트 생성, URL은 `${external.external-shop.url}`로 외부화 | `global/external/product/client/ExternalShopClient.java` |
| **응답 매핑** | 외부 API의 중첩 응답 구조를 전용 DTO로 받기 | `global/external/product/dto/ExternalProductResponse.java` |
| **재시도** | `@Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000))`로 일시적 실패 흡수 | `domain/product/service/ProductExternalService.java` |
| **페이지네이션 수집** | `isLast()`를 보고 마지막 페이지까지 순회하며 전량 적재 | `ProductExternalService.saveAllExternalProducts` |
| **체크 예외와 롤백** | 체크 예외는 기본적으로 롤백되지 않음 → `@Transactional(rollbackFor = ...)`로 명시 | `ProductService.updateProductPrice`, `global/exception/CustomCheckedException.java` |
| **롤백 제외** | 언체크 예외인데도 롤백하고 싶지 않을 때 `noRollbackFor` | `ProductService.reduceProductStockNoRollback` |
| **검증 테스트** | 롤백이 실제로 일어났는지 가격을 다시 읽어 확인 | `test/.../exception/ProductExceptionTest.java` |

### ✅ 체크포인트

- [ ] 외부 상점 API를 띄우고 상품을 전량 수집해봤다
- [ ] 외부 API를 일부러 죽여두고 `@Retryable`이 3번 시도하는 것을 로그로 확인했다
- [ ] 체크 예외와 언체크 예외의 기본 롤백 동작 차이를 설명할 수 있다
- [ ] `rollbackFor`를 빼면 테스트가 왜 실패하는지 설명할 수 있다
- [ ] 외부 API 호출을 트랜잭션 안에 넣는 것이 위험한 이유를 말할 수 있다

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-N`(일차별 완성 코드) 디렉토리로 구성됩니다.
`week-5/original`이 Part 03의 출발점이고, 각 주차의 `original`은 직전 주차 마지막 날의 코드에서 이어집니다. (`week-6/original`은 인증 코드가 단순화된 상태이고, Week 08은 별도 프로젝트입니다.)

| 주차 | 주제 | 시작 코드 | Day 1 | Day 2 | Day 3 | Day 4 |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| **Week 5** | 세션 · 캐시 · 인증 | `week-5/original` | `week-5/day-1` | `week-5/day-2` | `week-5/day-3` | `week-5/day-4` |
| **Week 6** | 트랜잭션 · 동시성 | `week-6/original` | `week-6/day-1` | — | `week-6/day-3` | `week-6/day-4` |
| **Week 7** | 비동기 · 외부 연동 | `week-7/original` | — | — | `week-7/day-3` | **`week-7/day-4`** 👈 |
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
| `week-7/day-3` | 주문 도메인과 작업 큐 — `@Async` · `REQUIRES_NEW` · 상태 전이 |
| **`week-7/day-4`** 👈 | OpenFeign 외부 연동, 재시도, 체크/언체크 예외와 롤백 규칙 |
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
cd ../../week-7/day-4

# 이전 단계와 비교해서 무엇이 추가됐는지 확인 (레포 루트에서 실행)
git diff --no-index week-7/day-3 week-7/day-4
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
src
├── main
│   ├── java/com/sparta/msa/example_part_3
│   │   ├── ExamplePart3Application.java                📝 UPDATED (@EnableFeignClients · @EnableRetry)
│   │   ├── domain/product/service
│   │   │   ├── ProductExternalService.java             ✨ NEW  # 외부 상품 수집 · @Retryable
│   │   │   └── ProductService.java                     📝 UPDATED (rollbackFor · noRollbackFor)
│   │   └── global
│   │       ├── exception/CustomCheckedException.java   ✨ NEW
│   │       └── external/product                        ✨ NEW
│   │           ├── client/ExternalShopClient.java      # @FeignClient 선언
│   │           └── dto/ExternalProductResponse.java    # 외부 응답 매핑
│   └── resources
│       └── application.yml                             📝 UPDATED (external.external-shop.url)
└── test/java/com/sparta/msa/example_part_3
    └── exception
        └── ProductExceptionTest.java                   ✨ NEW  # 롤백 동작 검증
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
cd sparta-msa-lesson-part-03/week-7/day-4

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
