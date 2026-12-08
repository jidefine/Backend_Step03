# 🤖 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 02** 강의에서 사용하는 Spring Boot + Spring AI 기반 예시 프로젝트입니다.
> Part 01에서 만든 커머스 도메인 위에 LLM 연동 · RAG · AI Agent를 한 단계씩 얹어갑니다.
> 주차·일차별 디렉토리로 나뉘어 있어, `main` 브랜치 하나에서 강의 진도에 맞춰 모든 단계의 코드를 볼 수 있습니다.

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3%20%7C%204.1-6DB33F?logo=springboot&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0%20%7C%202.0-6DB33F?logo=spring&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.4-02303A?logo=gradle&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)

---

## 📚 목차

- [이 저장소에 대하여](#-이-저장소에-대하여)
- [디렉토리 구성](#-디렉토리-구성)
- [레포지토리 구조](#-레포지토리-구조)
- [시작하기](#️-시작하기)

---

## 📌 이 저장소에 대하여

Part 02는 **Part 01에서 만든 커머스 서비스에 AI를 붙이는 과정**입니다.
`week-03/original`은 AI 코드가 없는 베이스이며, 이후 일차별 디렉토리에서 기능이 하나씩 추가됩니다.

| 주차          | 다루는 것                                                                                 | 강의 문서                          |
|-------------|---------------------------------------------------------------------------------------|--------------------------------|
| **Week 03** | Spring AI 입문 — `ChatClient`, 프롬프트 설계, 대화 맥락과 토큰, 스트리밍, 대화 영속화, 이미지 분석, 로컬 LLM(Ollama) | [`week-03/docs`](week-03/docs) |
| **Week 04** | 임베딩과 벡터 스토어(pgvector), RAG, Function Calling과 커스텀 Advisor                             | [`week-04/docs`](week-04/docs) |

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-XX`(일차별 완성 코드) 디렉토리로 구성됩니다.
**모든 일차 디렉토리는 각각 독립적으로 실행 가능한 전체 프로젝트**입니다. (`build.gradle`, `gradlew`, `src` 포함)

|                   주차                   |                 시작 코드                  |                Day 01                |                Day 02                |                Day 03                |                Day 04                |
|:--------------------------------------:|:--------------------------------------:|:------------------------------------:|:------------------------------------:|:------------------------------------:|:------------------------------------:|
|      **Week 03**<br/>Spring AI 입문      | [`week-03/original`](week-03/original) | [`week-03/day-01`](week-03/day-01) | [`week-03/day-02`](week-03/day-02) | [`week-03/day-03`](week-03/day-03) | [`week-03/day-04`](week-03/day-04) |
| **Week 04**<br/>RAG · Function Calling | [`week-04/original`](week-04/original) | [`week-04/day-01`](week-04/day-01) | [`week-04/day-02`](week-04/day-02) | [`week-04/day-03`](week-04/day-03) |                  —                   |

| 디렉토리               | 한 줄 요약                                                                  | 강의 문서                                      |
|--------------------|-------------------------------------------------------------------------|--------------------------------------------|
| `week-03/original` | Part 01에서 완성한 상품·주문·회원 도메인 (AI 기능 없음)                                   | —                                          |
| `week-03/day-01`   | `ChatClient` 첫 호출 — 프롬프트 템플릿, System Message, 구조화 출력, ChatOptions       | [day-01.md](week-03/docs/day-01.md)        |
| `week-03/day-02`   | 대화 맥락 유지, 토큰 사용량 측정, SSE 스트리밍 응답                                        | [day-02.md](week-03/docs/day-02.md)        |
| `week-03/day-03`   | 대화 이력 DB 영속화, 이미지 분석(Vision)                                            | [day-03.md](week-03/docs/day-03.md)        |
| `week-03/day-04`   | 로컬 LLM(Ollama) 연동과 추론 파라미터 튜닝                                           | [day-04.md](week-03/docs/day-04.md)        |
| `week-04/original` | Week 04 시작 코드 — `week-03/day-04` + Spring Boot 4.1.1 · Spring AI 2.0.1 업그레이드 | —                                          |
| `week-04/day-01`   | 임베딩과 pgvector 벡터 스토어, 문서 청킹·유사도 검색                                      | [day-01.md](week-04/docs/day-01.md)        |
| `week-04/day-02`   | RAG(검색 증강 생성) — 근거 문서 기반 답변과 출처 표시                                      | [day-02.md](week-04/docs/day-02.md)        |
| `week-04/day-03`   | Function Calling(`@Tool`)과 커스텀 Advisor 기반 대화 메모리                        | [day-03.md](week-04/docs/day-03.md)        |

```bash
# 이전 단계와 비교
git diff --no-index week-03/original week-03/day-01
```

---

## 📁 레포지토리 구조

```
sparta-msa-lesson-part-02
├── README.md
├── week-03
│   ├── docs                 # Week 03 강의 문서 (day-01.md ~ day-04.md)
│   ├── original             # 독립 Spring Boot 프로젝트 (build.gradle, gradlew, src …)
│   ├── day-01
│   ├── day-02
│   ├── day-03
│   └── day-04
└── week-04
    ├── docs                 # Week 04 강의 문서 (day-01.md ~ day-03.md)
    ├── original
    ├── day-01
    ├── day-02
    └── day-03
```

---

## ▶️ 시작하기

### 1. 사전 준비

| 필요 항목                       | 사용 디렉토리                                       |
|-----------------------------|-----------------------------------------------|
| **JDK 21**                  | 전체                                            |
| **PostgreSQL**              | 전체 (`localhost:5432`, DB `sparta`, `postgres` / `postgres`) |
| **pgvector 확장**             | `week-04/day-01` ~ `day-03`                   |
| **Google Gemini API Key**   | `week-03/day-01` ~ `day-03`, `week-04/day-01` ~ `day-03` |
| **Ollama** (`qwen2.5:3b`)   | `week-03/day-04`, `week-04/original`          |

```bash
# Docker로 PostgreSQL(+pgvector) 실행 (선택)
docker run -d --name sparta-postgres \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -e POSTGRES_DB=sparta \
  -p 5432:5432 pgvector/pgvector:pg16

# week-04/day-01 이후: pgvector 확장 생성 (최초 1회)
docker exec -it sparta-postgres psql -U postgres -d sparta -c "CREATE EXTENSION IF NOT EXISTS vector;"
```

> API Key는 각 디렉토리의 `src/main/resources/application.yml`에 있는 `GOOGLE_AI_GEMINI_API_KEY` 값을 본인 키로 바꿔서 사용합니다.

### 2. IDE에서 열기

IntelliJ에서 `week-03/day-01`처럼 **원하는 일차 디렉토리를 프로젝트로 열어** 사용합니다.

### 3. 특정 일차 실행

```bash
git clone https://github.com/KDT-Java-5/sparta-msa-lesson-part-02.git
cd sparta-msa-lesson-part-02/week-03/day-01

./gradlew bootRun
```

| 주소                                          | 설명         |
|---------------------------------------------|------------|
| http://localhost:8080                       | 애플리케이션     |
| http://localhost:8080/swagger-ui/index.html | Swagger UI |

---

<div align="center">

**Happy Coding! 🎉**

</div>
