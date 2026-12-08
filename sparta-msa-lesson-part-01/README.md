# 🚀 스파르타 MSA 과정 교안 예시 코드

> 스파르타 MSA 과정 **Part 01** 강의에서 사용하는 Spring Boot 기반 예시 프로젝트입니다.
> 주차·일차별 디렉토리로 나뉘어 있어, `main` 브랜치 하나에서 강의 진도에 맞춰 모든 단계의 코드를 볼 수 있습니다.

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.14.4-02303A?logo=gradle&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)

---

## 📚 목차

- [디렉토리 구성](#-디렉토리-구성)
- [레포지토리 구조](#-레포지토리-구조)
- [시작하기](#-시작하기)

---

## 🌿 디렉토리 구성

각 주차는 `original`(시작 코드)과 `day-XX`(일차별 완성 코드) 디렉토리로 구성되며, `extra`는 추가 학습 디렉토리입니다.
**모든 디렉토리는 각각 독립적으로 실행 가능한 전체 프로젝트**입니다. (`build.gradle`, `gradlew`, `src` 포함)

| 주차 | 시작 코드 | Day 01 | Day 02 | Day 03 | Day 04 / 추가 학습 |
|:---:|:---:|:---:|:---:|:---:|:---:|
| **Week 01** | [`week-01/original`](week-01/original) | [`week-01/day-01`](week-01/day-01) | [`week-01/day-02`](week-01/day-02) | [`week-01/day-03`](week-01/day-03) | [`week-01/day-04`](week-01/day-04) |
| **Week 02** | [`week-02/original`](week-02/original) | [`week-02/day-01`](week-02/day-01) | [`week-02/day-02`](week-02/day-02) | [`week-02/day-03`](week-02/day-03) | [`week-02/extra`](week-02/extra) (추가 학습) |

각 일차의 학습 내용과 체크포인트는 해당 디렉토리의 `README.md`를 참고하세요.

```bash
# 이전 단계와 비교
git diff --no-index week-01/original week-01/day-01
```

---

## 📁 레포지토리 구조

```
sparta-msa-lesson-part-01
├── README.md
├── week-01
│   ├── original             # Spring Boot 프로젝트 (build.gradle, gradlew, src …)
│   ├── day-01
│   ├── day-02
│   ├── day-03
│   └── day-04
└── week-02
    ├── original
    ├── day-01
    ├── day-02
    ├── day-03
    └── extra
```

---

## ▶️ 시작하기

### 1. 사전 준비

- **JDK 21**
- **PostgreSQL** — `localhost:5432`에 `sparta` 데이터베이스 생성 (일차별 README 참고)

### 2. IDE에서 열기

IntelliJ에서 `week-01/day-01`처럼 **원하는 일차 디렉토리를 프로젝트로 열어** 사용합니다.

### 3. 특정 일차 실행

```bash
git clone <repository-url>
cd sparta-msa-lesson-part-01/week-01/day-01

./gradlew bootRun
```

---

<div align="center">

**Happy Coding! 🎉**

</div>
