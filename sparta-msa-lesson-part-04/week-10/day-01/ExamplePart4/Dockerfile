FROM amazoncorretto:21-alpine-jdk

WORKDIR /app

# 로컬에서 ./gradlew clean bootJar 로 만든 실행 가능한 jar 를 복사한다
COPY build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
