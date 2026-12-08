# ---------- 1단계: 빌드 환경 ----------
# JDK 가 설치된 이미지를 'builder' 로 사용한다. (Gradle 은 gradlew 가 프로젝트에 맞는 버전을 내려받는다)
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

# 캐시 최적화: 자주 바뀌지 않는 Gradle 설정 파일을 먼저 복사한다
COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew

# 의존성만 먼저 내려받는다. build.gradle 이 바뀌지 않으면 이 레이어는 캐시를 재사용한다
RUN ./gradlew dependencies --no-daemon > /dev/null

# 소스 코드는 자주 바뀌므로 가장 마지막에 복사한다
COPY src ./src

# 실행 가능한 jar 만 빌드 (테스트는 CI 에서 수행한다고 가정하고 생략)
RUN ./gradlew bootJar -x test --no-daemon

# ---------- 2단계: 실행 환경 ----------
# JRE 만 있는 작은 이미지 (JDK, Gradle, 소스 코드는 최종 이미지에 포함되지 않는다)
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# 빌드 시 --build-arg PROFILE=prod 로 기본 프로필을 바꿀 수 있다 (기본값: dev)
ARG PROFILE=dev
# Spring Boot 는 SPRING_PROFILES_ACTIVE 환경 변수를 자동으로 읽는다
# (docker run -e SPRING_PROFILES_ACTIVE=... 로 실행 시점에 다시 덮어쓸 수 있다)
ENV SPRING_PROFILES_ACTIVE=${PROFILE}

# 보안: root 가 아닌 전용 사용자로 실행한다
RUN addgroup -S spring && adduser -S spring -G spring
USER spring

# builder 스테이지에서 만든 jar 만 가져온다
COPY --from=builder /app/build/libs/*.jar app.jar

EXPOSE 8080

# exec 형식으로 실행해야 java 가 PID 1 이 되어 docker stop 신호(SIGTERM)를 직접 받고 정상 종료한다
ENTRYPOINT ["java", "-jar", "app.jar"]
