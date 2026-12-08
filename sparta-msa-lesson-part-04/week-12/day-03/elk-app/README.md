# elk-app (교안 3일차 "의존성과 logback 설정" 참고 예제)

Spring Boot 3.4 이상에서 **라이브러리 없이** 설정만으로 JSON(logstash 형식) 로그를 남기는 예제입니다.
`spring-java-02` 는 `logstash-logback-encoder` + `logback-spring.xml` 을 쓰고, 이 예제는 아래 설정만 사용합니다.

```yaml
# src/main/resources/application.yaml
logging:
  file:
    name: logs/application.log
  structured:
    format:
      file: logstash      # 파일 로그를 logstash JSON 형식으로
```

```shell
cd week-12/day-03/elk-app
./gradlew bootRun                     # 8080 포트 (spring-java-02 와 동시에 실행하지 않는다)

curl http://localhost:8080/api/logs-test
curl http://localhost:8080/api/logs-test/users/7
curl http://localhost:8080/api/logs-test/error
tail -n 3 logs/application.log        # 한 줄에 JSON 하나, MDC(request_id 등) 포함
```

- 요청 정보는 `MdcLoggingFilter`(서블릿 필터)로 MDC 에 넣습니다. `spring-java-02` 의 `MdcLoggingInterceptor` 와 같은 역할입니다.
- 3일차 compose 의 Logstash 는 `spring-java-02/logs` 를 읽으므로, 이 앱의 로그를 ELK 로 보내려면 `docker-compose.yml` 의 `/log` 마운트 경로를 `./elk-app/logs` 로 바꿉니다.
