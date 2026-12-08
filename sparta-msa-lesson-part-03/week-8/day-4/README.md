# ⚙️ 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 03** 강의에서 사용하는 Spring Boot 기반 예시 프로젝트입니다.
> 세션과 캐시, 트랜잭션과 동시성, 비동기와 외부 연동, AOP와 테스트까지 한 서비스에 차례로 쌓아갑니다.
> 주차·일차별 디렉토리로 나뉘어 있어, 강의 진도에 맞춰 코드를 따라가며 학습할 수 있습니다.

> 📍 **현재 디렉토리: `week-8/day-4`** · 📖 강의 문서: [`week-8/docs/day-04.md`](../docs/day-04.md)

![Path](https://img.shields.io/badge/path-week--8%2Fday--4-FF6F00)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.0-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.2-02303A?logo=gradle&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)

---

## 📚 목차

- [Week 08 · Day 04 학습 내용](#-week-08--day-04-학습-내용)
- [디렉토리 구성](#-디렉토리-구성)
- [기술 스택](#-기술-스택)
- [프로젝트 구조](#-프로젝트-구조)
- [시작하기](#️-시작하기)

---

## 📌 Week 08 · Day 04 학습 내용

> **AI로 시작하는 백엔드 보안 점검** — SQL 인젝션, CSRF, CORS, 백도어의 원리를 이해하고,
> AI로 찾아낸 취약점을 사람이 검증·수정한 뒤 보안 회귀 테스트로 고정합니다. 강의 문서: [`week-8/docs/day-04.md`](../docs/day-04.md)

| 주제 | 내용 | 관련 파일 |
|---|---|---|
| **SQL 인젝션** | 값은 `?` 파라미터 바인딩, `ORDER BY` 컬럼은 화이트리스트로 검증 | `domain/product/repository/ProductSearchRepository.java` |
| **세션 로그인** | JSON 로그인 후 `SecurityContext`를 세션에 저장, 로그인 시 세션 ID 재발급(세션 고정 방지) | `domain/auth/controller/AuthController.java`, `global/security/**` |
| **CSRF** | 세션 쿠키 인증이므로 CSRF 보호 유지, `XSRF-TOKEN` 쿠키 → `X-XSRF-TOKEN` 헤더 | `global/security/SecurityConfig.java`, `GET /api/auth/csrf` |
| **CORS** | 허용 출처를 설정 파일(`cors.allowed-origins`)에서 명시적으로 주입, 와일드카드 금지 | `global/config/WebConfig.java` |
| **IDOR 방지** | 주문자는 요청 Body가 아닌 `@AuthenticationPrincipal`에서, 회원 수정·삭제는 본인만 | `OrderController`, `UserService.validateOwner` |
| **비밀번호 해시** | `BCryptPasswordEncoder`로 저장, 비밀번호 정책(8~64자, 영문+숫자) 강화 | `global/config/PasswordConfig.java`, `UserCreateRequest` |
| **에러 응답** | 예상하지 못한 예외는 일반 메시지로 응답하고 상세 내용은 서버 로그에만 | `global/exception/GlobalExceptionHandler.java` |
| **설정 점검** | DB 접속 정보 환경 변수화, Actuator는 `health`만, 운영 프로필에서 Swagger 비활성화 | `application.yml`, `application-prod.yml` |
| **AI 보안 규칙** | AI 에이전트가 코드를 작성할 때 지킬 보안 규칙 | `.clauderules` |
| **보안 회귀 테스트** | SQL 인젝션 · CSRF · CORS · 에러 노출 · 비밀번호 해시 · IDOR 테스트 | `test/.../security/**`, `test/.../controller/**` |

### ✅ 체크포인트

- [ ] `' OR '1'='1`로 상품을 검색해도 전체 상품이 조회되지 않는 것을 확인했다
- [ ] CSRF 토큰 없이 `POST /api/users/me/email`을 보내면 `403`이 나는 것을 확인했다
- [ ] 허용되지 않은 `Origin`의 Preflight 요청이 거부되는 것을 확인했다
- [ ] 다른 회원을 삭제하려 하면 `FORBIDDEN`이 반환되는 것을 확인했다
- [ ] DB에 저장된 `password_hash`가 평문이 아닌 것을 확인했다
- [ ] AI 점검 결과 중 오탐(False Positive)을 하나 이상 찾아 근거를 설명할 수 있다

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-N`(일차별 완성 코드) 디렉토리로 구성됩니다.
`week-5/original`이 Part 03의 출발점이고, 각 주차의 `original`은 직전 주차 마지막 날의 코드에서 이어집니다. (`week-6/original`은 인증 코드가 단순화된 상태이고, Week 08은 별도 프로젝트입니다.)

| 주차 | 주제 | 시작 코드 | Day 1 | Day 2 | Day 3 | Day 4 |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| **Week 5** | 세션 · 캐시 · 인증 | `week-5/original` | `week-5/day-1` | `week-5/day-2` | `week-5/day-3` | `week-5/day-4` |
| **Week 6** | 트랜잭션 · 동시성 | `week-6/original` | `week-6/day-1` | — | `week-6/day-3` | `week-6/day-4` |
| **Week 7** | 비동기 · 외부 연동 | `week-7/original` | — | — | `week-7/day-3` | `week-7/day-4` |
| **Week 8** | AOP · 테스트 · AI 활용 | `week-8/original` | `week-8/day-1` | `week-8/day-2` | `week-8/day-3` | **`week-8/day-4`** 👈 |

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
| `week-7/day-4` | OpenFeign 외부 연동, 재시도, 체크/언체크 예외와 롤백 규칙 |
| `week-8/original` | Week 08 시작 코드 (별도 프로젝트 · 아래 안내 참고) |
| `week-8/day-1` | AOP — 포인트컷 표현식과 `@Before` · `@Around` · `@AfterThrowing` |
| `week-8/day-2` | 주문 서비스 책임 분리 리팩터링 |
| `week-8/day-3` | Mockito 단위 테스트 — `@Mock` · `@InjectMocks` · `verify` |
| **`week-8/day-4`** 👈 | AI로 시작하는 백엔드 보안 점검 — SQL 인젝션 · CSRF · CORS · 인가 |

> ⚠️ **Week 08은 별도 프로젝트입니다.** Week 05~07은 `com.sparta.msa.example_part_3` 패키지의
> Spring Boot 3.2 프로젝트이고, Week 08 디렉토리들은 `com.sparta.bootcamp.msa_example` 패키지의
> Spring Boot 3.5 프로젝트입니다. 두 계열은 서로 다른 프로젝트이므로 비교하지 마세요.

```bash
# 원하는 강의 단계의 디렉토리로 이동
cd ../../week-8/day-4

# 이전 단계와 비교해서 무엇이 추가됐는지 확인 (레포 루트에서 실행)
git diff --no-index week-8/day-3 week-8/day-4
```

---

## 🛠 기술 스택

> Week 08은 Week 05~07과 다른 프로젝트입니다. 패키지는 `com.sparta.bootcamp.msa_example`입니다.

| 분류 | 사용 기술 |
|---|---|
| **Language / Build** | Java 21, Gradle 8.14.2 |
| **Framework** | Spring Boot 3.5.0 |
| **Web Server** | Undertow (Tomcat 대체) |
| **Persistence** | Spring Data JPA, QueryDSL 5.0, Flyway |
| **Database** | MySQL 8 |
| **Security** | Spring Security (세션 인증 · CSRF · CORS), BCrypt |
| **Validation** | Spring Validation (Hibernate Validator) |
| **Mapping** | MapStruct 1.5, Lombok |
| **API Docs** | springdoc-openapi (Swagger UI) |
| **Monitoring** | Spring Boot Actuator |
| **Test** | JUnit 5, Mockito 5.20, Spring Security Test |

---

## 📁 프로젝트 구조

```
.clauderules                                            ✨ NEW  # AI 에이전트용 보안 규칙
src
├── main/java/com/sparta/bootcamp/msa_example
│   ├── common
│   │   ├── exception/ServiceExceptionCode.java         📝 UPDATED  # FORBIDDEN, LOGIN_FAILED 등
│   │   └── response/ApiResponse.java                   📝 UPDATED  # 401 응답
│   ├── domain
│   │   ├── auth
│   │   │   ├── controller/AuthController.java          ✨ NEW  # 로그인, CSRF 토큰 발급
│   │   │   └── dto/LoginRequest.java                   ✨ NEW
│   │   ├── order
│   │   │   ├── controller/OrderController.java         📝 UPDATED  # 로그인 사용자로 주문
│   │   │   ├── dto/OrderRequest.java                   📝 UPDATED  # userId 제거 (IDOR 방지)
│   │   │   └── service/OrderService.java               📝 UPDATED
│   │   ├── product
│   │   │   ├── controller/ProductController.java       📝 UPDATED  # GET /api/products/search
│   │   │   ├── dto/ProductSearchResponse.java          ✨ NEW
│   │   │   ├── repository/ProductSearchRepository.java ✨ NEW  # 파라미터 바인딩 + 정렬 화이트리스트
│   │   │   └── service/ProductService.java             📝 UPDATED
│   │   └── user
│   │       ├── controller/UserController.java          📝 UPDATED  # 본인 확인, 이메일 변경
│   │       ├── dto/UserCreateRequest.java              📝 UPDATED  # 비밀번호 정책
│   │       ├── dto/UserEmailUpdateRequest.java         ✨ NEW
│   │       └── service/UserService.java                📝 UPDATED  # BCrypt 저장, validateOwner
│   └── global
│       ├── config/PasswordConfig.java                  ✨ NEW  # BCryptPasswordEncoder
│       ├── config/WebConfig.java                       ✨ NEW  # CORS 허용 출처
│       ├── exception/GlobalExceptionHandler.java       📝 UPDATED  # 내부 메시지 노출 차단
│       └── security
│           ├── LoginUser.java                          ✨ NEW
│           ├── LoginUserDetailsService.java            ✨ NEW
│           └── SecurityConfig.java                     ✨ NEW  # 세션 인증 + CSRF + CORS
├── main/resources
│   ├── application.yml                                 📝 UPDATED  # 환경 변수, 쿠키, Actuator
│   ├── application-prod.yml                            ✨ NEW  # 운영 설정 (Swagger 비활성화 등)
│   └── db/migration/V6__drop_username_column_from_users.sql
└── test/java/com/sparta/bootcamp/msa_example
    ├── domain/**/controller/*ControllerTest.java       📝 UPDATED  # 로그인 + CSRF 적용
    └── security
        ├── SqlInjectionTest.java                       ✨ NEW
        ├── CsrfTest.java                               ✨ NEW
        ├── CsrfTokenIssueTest.java                     ✨ NEW
        ├── CorsTest.java                               ✨ NEW
        └── ErrorResponseTest.java                      ✨ NEW
```

---

## ▶️ 시작하기

### 1. 사전 준비

- **JDK 21**
- **MySQL 8** — `localhost:3306`에 `sparta` 데이터베이스 생성

| 항목 | 값 |
|---|---|
| URL | `jdbc:mysql://localhost:3306/sparta` (기본값, 환경 변수 `DB_URL`로 변경 가능) |
| Username | 환경 변수 `DB_USERNAME` (필수) |
| Password | 환경 변수 `DB_PASSWORD` (필수) |

> DB 계정은 `application.yml`에 적지 않고 **환경 변수로만** 주입합니다. 환경 변수가 없으면 애플리케이션과
> 테스트가 실행되지 않는 것이 정상입니다. CORS 허용 출처는 `CORS_ALLOWED_ORIGINS`로 지정합니다
> (기본값 `http://localhost:3000`).

```bash
# 터미널에서 실행 전에 설정 (IntelliJ는 Run Configuration의 Environment variables에 입력)
export DB_USERNAME=root
export DB_PASSWORD=root
```

```bash
# Docker로 MySQL 실행 (선택)
docker run -d --name sparta-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=sparta \
  -p 3306:3306 mysql:8
```

> Week 08 프로젝트는 `ddl-auto: update`와 Flyway를 함께 씁니다. Week 05~07 디렉토리와 같은
> `sparta` 스키마를 쓰면 테이블이 섞이므로, 별도 스키마를 만들어 쓰는 것을 권합니다.

### 2. 클론 및 빌드

```bash
git clone https://github.com/KDT-Java-5/sparta-msa-lesson-part-03.git
cd sparta-msa-lesson-part-03/week-8/day-4

./gradlew build
```

### 3. 실행

```bash
./gradlew bootRun
```

| 주소 | 설명 |
|---|---|
| http://localhost:8080 | 애플리케이션 |
| http://localhost:8080/swagger-ui/index.html | Swagger UI |

### 🔗 API 목록

| Method | URL | 설명 |
|:---:|---|---|
| `GET` | `/api/auth/csrf` | CSRF 토큰 발급 (`XSRF-TOKEN` 쿠키) |
| `POST` | `/api/auth/login` | 로그인 (세션 생성) |
| `POST` | `/api/auth/logout` | 로그아웃 |
| `GET` | `/api/products` | 상품 목록 조회 |
| `GET` | `/api/products/search` | 상품 검색 (`name`, `sort`) |
| `GET` | `/api/products/{id}` | 상품 단건 조회 |
| `POST` | `/api/products` | 상품 등록 🔒 |
| `DELETE` | `/api/products/{id}` | 상품 삭제 🔒 |
| `POST` | `/api/categories` | 카테고리 등록 🔒 |
| `POST` | `/api/orders` | 주문 생성 (로그인 사용자 기준) 🔒 |
| `GET` | `/api/users` | 회원 목록 조회 🔒 |
| `GET` | `/api/users/{userId}` | 회원 단건 조회 🔒 |
| `POST` | `/api/users` | 회원 등록 |
| `POST` | `/api/users/me/email` | 내 이메일 변경 🔒 |
| `PUT` | `/api/users/{userId}` | 회원 수정 (본인만) 🔒 |
| `DELETE` | `/api/users/{userId}` | 회원 삭제 (본인만) 🔒 |

> 🔒 표시는 로그인이 필요합니다. `GET`을 제외한 모든 요청은 `X-XSRF-TOKEN` 헤더에 CSRF 토큰을 담아야 합니다.

### 4. 테스트

```bash
./gradlew test
```

---

<div align="center">

**Happy Coding! 🎉**

</div>
