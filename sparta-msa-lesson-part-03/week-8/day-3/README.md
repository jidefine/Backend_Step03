# ⚙️ 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 03** 강의에서 사용하는 Spring Boot 기반 예시 프로젝트입니다.
> 세션과 캐시, 트랜잭션과 동시성, 비동기와 외부 연동, AOP와 테스트까지 한 서비스에 차례로 쌓아갑니다.
> 주차·일차별 디렉토리로 나뉘어 있어, 강의 진도에 맞춰 코드를 따라가며 학습할 수 있습니다.

> 📍 **현재 디렉토리: `week-8/day-3`** · 📖 강의 문서: [`week-8/docs/day-03.md`](../docs/day-03.md)

![Path](https://img.shields.io/badge/path-week--8%2Fday--3-FF6F00)
![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.0-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.2-02303A?logo=gradle&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)

---

## 📚 목차

- [Week 08 · Day 03 학습 내용](#-week-08--day-03-학습-내용)
- [디렉토리 구성](#-디렉토리-구성)
- [기술 스택](#-기술-스택)
- [프로젝트 구조](#-프로젝트-구조)
- [시작하기](#️-시작하기)

---

## 📌 Week 08 · Day 03 학습 내용

> **단위 테스트** — `@SpringBootTest`로 전체 컨텍스트를 띄우는 대신, 가짜 리포지토리를 끼워
> 서비스 로직만 빠르게 검증합니다.

| 주제 | 내용 | 관련 파일 |
|---|---|---|
| **Mockito 확장** | `@ExtendWith(MockitoExtension.class)` — 스프링 컨텍스트 없이 실행 | `test/.../order/service/OrderProcessServiceTest.java` |
| **@Mock / @InjectMocks** | 의존 리포지토리는 가짜로, 테스트 대상에는 그 가짜들을 주입 | 〃 |
| **스텁** | `when(...).thenReturn(...)`으로 반환값을 정해두기 | 〃 |
| **ID 주입** | `ReflectionTestUtils.setField`로 setter 없는 엔티티에 PK 심기 | 〃 |
| **AAA 패턴** | Arrange(준비) → Act(실행) → Assert(검증) 구조와 `@DisplayName` | 〃 |
| **호출 검증** | `verify(repo, times(1))` · `verify(repo, never())`로 부수효과 확인 | 〃 |
| **예외 테스트** | `assertThrows`로 재고 부족·존재하지 않는 상품 케이스 검증 | 〃 |
| **죽은 코드 제거** | 리팩터링으로 쓰이지 않게 된 `OrderService.createOrder` 삭제 | `domain/order/service/OrderService.java` |

### ✅ 체크포인트

- [ ] `./gradlew test`로 테스트가 통과하는 것을 확인했다
- [ ] `@SpringBootTest`와 `@ExtendWith(MockitoExtension.class)`의 실행 속도를 비교했다
- [ ] `verify(..., never())`로 무엇을 검증하는지 설명할 수 있다
- [ ] 재고가 부족할 때 `orderProductRepository.saveAll`이 호출되지 않아야 하는 이유를 설명할 수 있다
- [ ] 단위 테스트가 잡지 못하는 결함(실제 쿼리, 트랜잭션, 매핑)이 무엇인지 말할 수 있다

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-N`(일차별 완성 코드) 디렉토리로 구성됩니다.
`week-5/original`이 Part 03의 출발점이고, 각 주차의 `original`은 직전 주차 마지막 날의 코드에서 이어집니다. (`week-6/original`은 인증 코드가 단순화된 상태이고, Week 08은 별도 프로젝트입니다.)

| 주차 | 주제 | 시작 코드 | Day 1 | Day 2 | Day 3 | Day 4 |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| **Week 5** | 세션 · 캐시 · 인증 | `week-5/original` | `week-5/day-1` | `week-5/day-2` | `week-5/day-3` | `week-5/day-4` |
| **Week 6** | 트랜잭션 · 동시성 | `week-6/original` | `week-6/day-1` | — | `week-6/day-3` | `week-6/day-4` |
| **Week 7** | 비동기 · 외부 연동 | `week-7/original` | — | — | `week-7/day-3` | `week-7/day-4` |
| **Week 8** | AOP · 테스트 · AI 활용 | `week-8/original` | `week-8/day-1` | `week-8/day-2` | **`week-8/day-3`** 👈 | `week-8/day-4` |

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
| **`week-8/day-3`** 👈 | Mockito 단위 테스트 — `@Mock` · `@InjectMocks` · `verify` |
| `week-8/day-4` | AI 코딩 에이전트로 기능 고도화 (캐시 · 검색 · 결제 연동) |

> ⚠️ **Week 08은 별도 프로젝트입니다.** Week 05~07은 `com.sparta.msa.example_part_3` 패키지의
> Spring Boot 3.2 프로젝트이고, Week 08 디렉토리들은 `com.sparta.bootcamp.msa_example` 패키지의
> Spring Boot 3.5 프로젝트입니다. 두 계열은 서로 다른 프로젝트이므로 비교하지 마세요.

```bash
# 원하는 강의 단계의 디렉토리로 이동
cd ../../week-8/day-3

# 이전 단계와 비교해서 무엇이 추가됐는지 확인 (레포 루트에서 실행)
git diff --no-index week-8/day-2 week-8/day-3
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
| **Validation** | Spring Validation (Hibernate Validator) |
| **Mapping** | MapStruct 1.5, Lombok |
| **API Docs** | springdoc-openapi (Swagger UI) |
| **Monitoring** | Spring Boot Actuator |
| **Test** | JUnit 5, Mockito 5.20 |

---

## 📁 프로젝트 구조

```
src
├── main/java/com/sparta/bootcamp/msa_example
│   └── domain/order/service
│       └── OrderService.java                           📝 UPDATED  # 쓰이지 않는 createOrder 제거
└── test/java/com/sparta/bootcamp/msa_example
    └── domain/order/service
        └── OrderProcessServiceTest.java                ✨ NEW  # Mockito 단위 테스트
```

---

## ▶️ 시작하기

### 1. 사전 준비

- **JDK 21**
- **MySQL 8** — `localhost:3306`에 `sparta` 데이터베이스 생성

| 항목 | 값 |
|---|---|
| URL | `jdbc:mysql://localhost:3306/sparta` |
| Username | `root` |
| Password | `root` |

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
cd sparta-msa-lesson-part-03/week-8/day-3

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
| `GET` | `/api/products` | 상품 목록 조회 |
| `GET` | `/api/products/{id}` | 상품 단건 조회 |
| `POST` | `/api/products` | 상품 등록 |
| `POST` | `/api/categories` | 카테고리 등록 |
| `POST` | `/api/orders` | 주문 생성 |
| `GET` | `/api/users` | 회원 목록 조회 |
| `GET` | `/api/users/{userId}` | 회원 단건 조회 |
| `POST` | `/api/users` | 회원 등록 |
| `PUT` | `/api/users/{userId}` | 회원 수정 |
| `DELETE` | `/api/users/{userId}` | 회원 삭제 |

### 4. 테스트

```bash
./gradlew test
```

---

<div align="center">

**Happy Coding! 🎉**

</div>
