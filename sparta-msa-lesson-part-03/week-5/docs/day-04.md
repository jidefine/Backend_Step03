# 4일차. Redis를 활용한 사용자 인증

### **이번에 배울 것**

<aside>
❗ 이 학습 자료는 **스프링 시큐리티(Spring Security)**, **스프링 세션(Spring Session)**, 그리고 **레디스(Redis)**를 활용해 REST API의 인증 시스템을 구축하는 방법을 다룹니다. 

이 자료를 통해 스프링 시큐리티를 사용해 REST API의 인증 및 권한 부여를 구현하고, 스프링 세션과 레디스를 연동하여 세션 정보를 외부화하며, 다중 서버 환경에서 세션을 공유하는 원리를 이해할 수 있을 겁니다.
또한, HTTP Basic 인증 방식으로 REST API에 접근하는 방법을 익히고, 간단한 API 엔드포인트를 통해 인증 및 권한 부여가 제대로 동작하는지 직접 확인할 수 있습니다.

</aside>

## 사용자 인증에 Redis 활용: Spring Security 및 Spring Session 연동

Spring Security와 Spring Session을 Redis와 연동하여 사용자 인증 및 권한 부여를 구현하는 방법을 학습합니다. 특히, 여러 서버에 걸쳐 세션 데이터를 공유하여 수평 확장성을 확보하는 데
초점을 맞춥니다.

### 왜 Redis일까?

여러분이 온라인 쇼핑몰의 백엔드 개발자라고 가정해 봅시다.

**1단계: 서버 1대로 시작**

처음에는 서버 한 대로 충분했어요. 사용자가 로그인하면 톰캣이 서버 메모리에 세션을 만들고, 브라우저에는 `JSESSIONID` 쿠키를 내려줍니다. 아무 문제 없이 잘 동작하죠.

**2단계: 트래픽이 늘어 서버를 2대로 확장**

이벤트 기간에 사용자가 몰려서 서버를 한 대 더 띄우고 앞에 로드 밸런서를 두었어요. 그런데 이상한 문의가 들어오기 시작합니다.

"장바구니에 담으려고 하면 자꾸 로그인하라고 나와요."

```
사용자 ──로그인──▶ 로드밸런서 ──▶ 서버 A (세션 저장: 메모리)
사용자 ──장바구니──▶ 로드밸런서 ──▶ 서버 B (세션 없음 → 401!)
```

로그인은 서버 A에서 했는데, 다음 요청이 서버 B로 가버린 거예요. 서버 B의 메모리에는 그 사용자의 세션이 없습니다.

**3단계: 해결 방법을 찾아봅니다**

| 방법                    | 내용                                 | 한계                                             |
|-----------------------|------------------------------------|------------------------------------------------|
| 스티키 세션                | 로드 밸런서가 같은 사용자를 항상 같은 서버로 보냄       | 서버 A가 죽으면 그 서버의 사용자 전원이 로그아웃됨. 부하가 고르게 분산되지 않음 |
| 세션 클러스터링              | 서버끼리 세션을 서로 복제                     | 서버가 늘어날수록 복제 비용이 급증                            |
| JWT                   | 서버가 상태를 저장하지 않고, 토큰 자체에 사용자 정보를 담음 | 아래에서 설명                                        |
| **외부 세션 저장소 (Redis)** | 모든 서버가 하나의 Redis에서 세션을 조회          | Redis 자체의 가용성 관리 필요                            |

**4단계: JWT로 가면 끝일까요?**

JWT를 쓰면 서버가 세션을 저장하지 않으니 서버를 몇 대로 늘려도 상관없어요. 그런데 기획팀에서 이런 요구사항이 내려옵니다.

<aside>
⚠️

- "계정이 도용된 것 같다는 신고가 들어오면, **그 사용자를 즉시 로그아웃**시켜 주세요."
- "비밀번호를 바꾸면 **다른 기기의 로그인은 모두 해제**돼야 합니다."
- "한 계정은 **한 기기에서만** 로그인할 수 있게 해 주세요."

</aside>

JWT는 한 번 발급하면 **만료 시간까지 서버가 회수할 방법이 없어요.** 토큰이 클라이언트에 있고, 서버는 서명만 검증하기 때문이죠. 결국 이 요구사항을 맞추려면 "무효화된 토큰 목록(블랙리스트)"을 어딘가에
저장하고 매 요청마다 확인해야 하는데, 그 저장소로 보통 Redis를 씁니다.

**즉시 로그아웃이 필요해지는 순간, JWT도 결국 서버에 상태를 저장하게 됩니다.** "상태가 없다"는 JWT의 가장 큰 장점이 희석되는 거예요.

**5단계: 세션 + Redis라면?**

```
사용자 ──로그인──▶ 서버 A ──세션 저장──▶ ┐
                                        Redis
사용자 ──장바구니──▶ 서버 B ──세션 조회──▶ ┘  (같은 세션 발견 → 200 OK)
```

- 서버가 몇 대든 모두 같은 Redis를 바라보므로 **어느 서버로 가도 로그인이 유지**돼요.
- 강제 로그아웃은 **Redis에서 해당 세션 키를 삭제**하면 끝이에요. 다음 요청부터 바로 차단됩니다.
- 기존 세션 방식 코드를 거의 바꾸지 않고, Spring Session 의존성과 설정만으로 적용할 수 있어요.

| 항목              | 세션 + Redis                        | JWT                            |
|-----------------|-----------------------------------|--------------------------------|
| 인증 상태 저장 위치     | 서버 측 (Redis)                      | 클라이언트 (토큰)                     |
| 클라이언트가 가진 것     | 의미 없는 세션 ID                       | 사용자 정보가 담긴 토큰                  |
| 서버 확장           | Redis 공유로 해결                      | 기본적으로 문제 없음                    |
| 즉시 로그아웃 / 강제 만료 | 키 삭제로 간단히 가능                      | 어려움 (블랙리스트 필요)                 |
| 동시 로그인 제한       | 구현 쉬움                             | 별도 저장소 필요                      |
| 요청마다 드는 비용      | Redis 조회 1회 (보통 1ms 미만)           | 서명 검증 (저장소 조회 없음)              |
| 탈취 시 피해         | 서버에서 세션 삭제로 즉시 차단                 | 만료 전까지 사용 가능                   |
| 잘 맞는 환경         | 같은 도메인의 웹 서비스, 관리형 계정 통제가 중요한 서비스 | 여러 서비스·도메인 간 인증, 외부 API, 모바일 앱 |

<aside>
💡

**어느 한쪽이 정답은 아니에요.**

JWT는 서로 다른 서비스 간에 인증 정보를 전달해야 할 때 강력하고, 세션은 서버가 사용자 상태를 통제해야 할 때 강력합니다. 중요한 건 "왜 이 방식을 선택했는지 설명할 수 있는 것"이에요. 습관적으로 JWT를
선택하지 않았는지 한번 돌아보세요.

</aside>

### 스프링 시큐리티 (Spring Security)

!image.png

Spring Security는 Spring 기반 애플리케이션의 보안을 위한 사실상의 표준 프레임워크입니다. 복잡한 인증(Authentication) 및 권한 부여(Authorization) 로직을 유연하고 강력하게
처리할 수 있도록 설계되었습니다.

- **인증 (Authentication)**: 사용자가 **누구인지 확인**하는 과정입니다. 일반적으로 사용자 이름과 비밀번호를 검증하여 신원을 확인합니다 (예: 로그인). 성공적으로 인증되면
  `Authentication` 객체가 생성되어 `SecurityContext`에 저장됩니다.
- **권한 부여 (Authorization)**: **인증된 사용자가 특정 리소스(API 엔드포인트, 데이터, 서비스 메서드 등)에 접근할 수 있는지 결정**하는 과정입니다. 사용자가 가진 권한(
  Roles/Authorities)을 기반으로 접근을 허용하거나 거부합니다.

### 스프링 세션 (Spring Session)

Spring Session은 HTTP 세션 관리를 위한 Spring 프로젝트입니다. 전통적인 서블릿 컨테이너(Tomcat, Jetty 등)의 인메모리 세션 방식은 단일 서버 환경에서는 문제가 없지만, 여러 서버를
사용하는 분산 환경(마이크로서비스, 로드 밸런싱)에서는 세션 불일치 문제가 발생합니다. Spring Session은 이러한 문제를 해결하기 위해 세션 데이터를 **Redis, JDBC, MongoDB 등 외부
저장소에 저장할 수 있도록 추상화**합니다.

- **수평 확장성 (Horizontal Scalability) 확보**: 세션 데이터가 특정 서버의 메모리에 묶여 있지 않고 외부 Redis에 저장되므로, 여러 대의 애플리케이션 서버가 동일한 세션 정보에 접근할
  수 있게 됩니다. 이는 사용자 요청이 어떤 서버로 라우팅되더라도 끊김 없는 세션 유지를 가능하게 하여 서비스의 가용성과 확장성을 크게 향상시킵니다.
- **세션 공유**: 클라이언트가 한 서버에서 로그인한 후, 다른 서버로 요청을 보내도 동일한 세션 정보를 Redis에서 가져와 사용할 수 있습니다.

### HTTP Basic 인증

HTTP Basic 인증은 클라이언트가 HTTP 요청 헤더에 사용자 이름과 비밀번호를 `Base64`로 인코딩하여 포함하는 **가장 기본적인 인증 방식**입니다.

- **작동 방식**:
    1. 클라이언트가 보호된 리소스에 접근하려 할 때, `Authorization` 헤더 없이 요청을 보냅니다.
    2. 서버는 401 Unauthorized 응답과 함께 `WWW-Authenticate: Basic realm="..."` 헤더를 반환하여 클라이언트에게 인증을 요구합니다.
    3. 클라이언트는 사용자 이름과 비밀번호를 `username:password` 형태로 조합한 후 `Base64`로 인코딩하여 `Authorization: Basic [인코딩된 문자열]` 형식으로 요청 헤더에
       포함하여 다시 보냅니다.
    4. 서버는 이 헤더를 디코딩하여 사용자 정보를 확인하고, 인증이 성공하면 요청을 처리합니다.
    5. **초기 인증 후, 서버는 일반적으로 `JSESSIONID`와 같은 세션 쿠키를 클라이언트에게 발급**합니다. 클라이언트는 이후 요청부터 이 세션 쿠키를 사용하여 별도의 `Authorization` 헤더
       없이 인증 상태를 유지합니다. **Spring Session을 사용하면 쿠키 이름이 `SESSION`으로 바뀌고, 이 값을 기반으로 Redis에서 세션 데이터를 찾아 사용자 정보를 로드**합니다.

### 프로젝트 설정 및 의존성

Gradle을 사용하여 Spring Boot 프로젝트를 설정합니다. 아래 의존성들을 `build.gradle` 파일에 추가하여 Spring Security, Spring Session, 그리고 Redis 연동을
준비합니다.

```groovy
dependencies {
    // Spring Security 프레임워크를 통합하기 위한 의존성
    implementation 'org.springframework.boot:spring-boot-starter-security'

    // Spring Session과 Redis를 연동하기 위한 의존성
    // 이 의존성을 추가하면 Redis를 세션 저장소로 사용할 수 있도록 Spring Session이 자동 구성됩니다.
    implementation 'org.springframework.session:spring-session-data-redis'

    // Spring Data Redis: Redis 클라이언트를 추상화하고 Spring의 데이터 접근 계층과 통합합니다.
    // 내부적으로 Lettuce(기본) 또는 Jedis 클라이언트를 사용합니다.
    implementation 'org.springframework.boot:spring-boot-starter-data-redis'
}
```

<aside>
💡

로컬 개발 환경에서 Redis를 사용하려면 Redis 서버가 실행 중이어야 합니다. 가장 간단한 방법은 Docker를 사용하는 것입니다. 다음 명령어를 터미널에서 실행하여 Redis 컨테이너를 실행할 수 있습니다:

```bash
docker run --name redis-server -p 6379:6379 -d redis
```

</aside>

- `docker run`: 새 Docker 컨테이너를 실행합니다.
- `--name redis-server`: 컨테이너 이름을 지정합니다.
- `-p 6379:6379`: 호스트 머신의 6379번 포트를 컨테이너의 6379번 포트에 연결(포트 포워딩)합니다.
- `-d`: 컨테이너를 백그라운드(detached mode)에서 실행합니다.
- `redis`: 사용할 Docker 이미지 이름입니다 (공식 Redis 이미지)

컨테이너가 잘 실행되는지 `docker ps` 명령어로 확인할 수 있습니다.

## Spring Session 활성화 (Redis 사용)

Spring Session을 사용하면 여러 서버 인스턴스 간에 세션을 공유하고 관리할 수 있습니다. Redis를 세션 저장소로 사용하면, 애플리케이션 서버가 재시작되더라도 사용자 세션 정보가 유지됩니다.

### @EnableRedisIndexedHttpSession 어노테이션

`@EnableRedisIndexedHttpSession` 어노테이션은 설정 클래스에 붙여 Redis를 HTTP 세션 저장소로 사용하도록 Spring Session을 설정합니다.

```java

@Configuration
@EnableRedisIndexedHttpSession
public class SessionConfig {

    @Bean
    public RedisSerializer<Object> springSessionDefaultRedisSerializer() {
        return new JdkSerializationRedisSerializer(getClass().getClassLoader());
    }

    @Bean
    public SessionRegistry sessionRegistry(RedisIndexedSessionRepository sessionRepository) {
        return new SpringSessionBackedSessionRegistry<>(sessionRepository);
    }

}
```

Redis 세션을 켜는 어노테이션은 두 가지이고, 등록되는 저장소가 다릅니다.

| 어노테이션                            | 등록되는 저장소                        | 세션 ID로 조회 | 사용자(principal)별 조회 |
|----------------------------------|---------------------------------|-----------|--------------------|
| `@EnableRedisHttpSession`        | `RedisSessionRepository`        | O         | X                  |
| `@EnableRedisIndexedHttpSession` | `RedisIndexedSessionRepository` | O         | O                  |

로그인 유지만 필요하다면 `@EnableRedisHttpSession`으로 충분합니다. 하지만 **강제 로그아웃과 동시 로그인 제한**은 "이 사용자의 세션 전부"를 찾아야 하므로, 사용자별
인덱스를 함께 저장하는 `RedisIndexedSessionRepository`가 필요합니다.

**세션 직렬화기에 클래스로더를 지정하는 이유**

세션은 Java 직렬화로 Redis에 저장되고, 요청마다 다시 객체로 역직렬화됩니다. `RedisSerializer.java()`처럼 클래스로더를 지정하지 않으면, IDE에서 **spring-boot-devtools**로
실행할 때 문제가 생깁니다.

- devtools는 빠른 재시작을 위해 프로젝트 코드(`CustomUserDetails` 등)를 별도의 `RestartClassLoader`로 불러옵니다.
- 클래스로더를 지정하지 않은 직렬화기는 세션 속 `CustomUserDetails`를 **기본 클래스로더**로 불러옵니다.
- JVM에서는 이름이 같아도 클래스로더가 다르면 다른 클래스입니다. 그래서 `@AuthenticationPrincipal CustomUserDetails`의 타입 검사가 실패하고, 예외 없이 **null이
  주입**됩니다. 권한 객체(`SimpleGrantedAuthority`)는 라이브러리 클래스라 문제가 없으므로, 권한 검사는 통과하고 컨트롤러에서 `NullPointerException`이 납니다.

`getClass().getClassLoader()`를 넘기면 이 설정 클래스를 불러온 클래스로더로 역직렬화합니다. devtools로 실행하면 `RestartClassLoader`, jar로 실행하면 기본 클래스로더가
쓰이므로 두 환경 모두에서 동작합니다.

### **CustomUserDetailsService와 CustomUserDetails 설정**

```java

@Getter
public class CustomUserDetails implements UserDetails, CredentialsContainer, Serializable {

    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final String email;
    private final Role role;
    private String password;

    public CustomUserDetails(Long userId, String email, Role role, String password) {
        this.userId = userId;
        this.email = email;
        this.role = role;
        this.password = password;
    }

    public static CustomUserDetails from(User user) {
        return new CustomUserDetails(user.getId(), user.getEmail(), user.getRole(), user.getPassword());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void eraseCredentials() {
        this.password = null;
    }

}
```

```java

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        return CustomUserDetails.from(user);
    }
}
```

Spring Security에서 사용자 정보를 로드하고 관리하기 위해 구현하는 클래스입니다.

- **`CustomUserDetails`:** `UserDetails` 인터페이스를 구현하여 사용자의 세부 정보(사용자 이름, 비밀번호, 권한 등)를 정의합니다. 여기서 `getPassword()`는 해시된
  비밀번호를 반환하며, `getAuthorities()`는 사용자의 권한을 반환합니다.
- **`CustomUserDetailsService`:** `UserDetailsService` 인터페이스를 구현하며, 사용자의 이메일(또는 사용자 이름)을 기반으로 데이터베이스에서 사용자 정보를 조회하고
  `CustomUserDetails` 객체로 반환합니다.
- **`CredentialsContainer`:** 인증이 끝나면 `ProviderManager`가 `eraseCredentials()`를 호출해 비밀번호를 지웁니다. 로그인 후 `CustomUserDetails`
  는 세션에 담겨 Redis에 저장되므로, 비밀번호 해시가 Redis에 남지 않게 하기 위함입니다.
- Spring Security에서는 모든 역할에 ROLE_ 접두사를 붙이는 것이 규칙입니다:
    - ROLE_USER - 일반 사용자
    - ROLE_ADMIN - 관리자
- `getAuthorities()`는 `User`의 `role` 값(`USER`, `ADMIN`)에 `ROLE_` 접두사를 붙여 권한을 만듭니다. 역할을 추가하는 과정은 아래 심화 섹션의
  [관리자 회원가입](#관리자-회원가입)에서 다룹니다.

### 스프링 시큐리티 설정

`SecurityConfig` 클래스는 애플리케이션의 인증 및 권한 부여 규칙을 정의합니다. REST API 환경에 맞춰 세션 기반 인증을 활용하고, 보안 정책을 설정합니다.

```java

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    public static final String[] SECURITY_EXCLUDE_PATHS = {
            "/public/**", "/api/swagger-ui/**", "/swagger-ui/**", "/swagger-ui.html",
            "/api/v3/api-docs/**", "/v3/api-docs/**", "/favicon.ico", "/actuator/**",
            "/swagger-resources/**", "/external/**", "/api/auth/register", "/api/auth/admin/register",
            "/api/auth/login"
    };

    private static final int MAXIMUM_SESSIONS = 1;

    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, SessionRegistry sessionRegistry)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository())
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                // 동시 로그인 제한으로 만료 표시된 세션이 들어오면 로그아웃시키고 JSON으로 알립니다.
                .addFilter(new ConcurrentSessionFilter(sessionRegistry, event ->
                        writeError(event.getResponse(), DomainExceptionCode.SESSION_EXPIRED)
                ))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(SECURITY_EXCLUDE_PATHS).permitAll()
                        .requestMatchers("/api/auth/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").hasAnyRole("USER", "ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                writeError(response, DomainExceptionCode.UNAUTHORIZED_ACCESS)
                        )
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                writeError(response, DomainExceptionCode.ACCESS_DENIED)
                        )
                );

        return http.build();
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(
            SessionRegistry sessionRegistry) {
        ConcurrentSessionControlAuthenticationStrategy concurrentSessionControl =
                new ConcurrentSessionControlAuthenticationStrategy(sessionRegistry);
        concurrentSessionControl.setMaximumSessions(MAXIMUM_SESSIONS);
        concurrentSessionControl.setExceptionIfMaximumExceeded(false);

        return new CompositeSessionAuthenticationStrategy(List.of(
                concurrentSessionControl,
                new ChangeSessionIdAuthenticationStrategy(),
                new RegisterSessionAuthenticationStrategy(sessionRegistry)
        ));
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private void writeError(HttpServletResponse response, DomainExceptionCode code)
            throws IOException {
        response.setStatus(code.getStatus().value());
        response.setContentType("application/json;charset=UTF-8");
        ApiResponse<Void> errorResponse = ApiResponse.<Void>builder()
                .error(ApiResponse.Error.of(code.name(), code.getMessage()))
                .build();
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
}
```

**핵심 빈(Bean) 정의**

filterChain(HttpSecurity http) 이 메소드는 Spring Security 필터 체인을 구성하는 핵심입니다.

| 구성 요소                                                      | 설정 내용                                                                                                                         |
|------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------|
| `csrf(AbstractHttpConfigurer::disable)`                    | **CSRF 보호를 비활성화**합니다. 실습을 단순하게 하기 위한 설정입니다. 세션 쿠키로 인증하는 서비스를 운영에 올릴 때는 CSRF 토큰이나 `SameSite` 쿠키 설정으로 CSRF를 막아야 합니다.            |
| `securityContext(context -> ...)`                          | `SecurityContext`를 어디에 저장하고 어디서 불러올지 설정합니다. `SecurityContext`는 "현재 누가 로그인했는지", "어떤 권한을 가졌는지"를 담는 컨테이너입니다.                     |
| `securityContextRepository()`                              | `HttpSessionSecurityContextRepository`를 사용하여 인증 정보를 **HTTP 세션에 저장/로드**하도록 지정합니다. 이는 세션 기반 인증의 핵심입니다.                          |
| `sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)` | **세션이 필요한 경우에만 생성**합니다. 기본값이지만 세션 기반 인증임을 드러내기 위해 명시합니다.                                                                      |
| `addFilter(new ConcurrentSessionFilter(...))`              | 요청마다 세션이 **만료 표시**되었는지 확인하고, 만료되었다면 로그아웃시킨 뒤 `SESSION_EXPIRED` JSON을 응답합니다. 동시 로그인 제한에서 밀려난 기기가 받는 응답입니다.                     |
| `.requestMatchers(SECURITY_EXCLUDE_PATHS).permitAll()`     | 제외 경로에 대해서는 **인증 없이 접근을 허용**합니다. `/api/auth` 전체가 아니라 **회원가입(일반·관리자)과 로그인만** 열어 둡니다. 상태 조회·로그아웃은 로그인한 사용자만 호출할 수 있어야 하기 때문입니다. |
| `.requestMatchers("/api/auth/admin/**").hasRole("ADMIN")`  | `ROLE_ADMIN` 권한을 가진 **관리자만** 접근을 허용합니다. 더 구체적인 경로를 먼저 적어야 합니다. 규칙은 위에서부터 차례로 검사해서 처음 맞는 규칙을 적용하기 때문입니다.                       |
| `.requestMatchers("/api/**").hasAnyRole("USER", "ADMIN")`  | 일반 사용자와 관리자 모두 접근을 허용합니다. `hasRole("USER")`로 두면 관리자가 일반 API를 호출할 수 없습니다.                                                      |
| `.anyRequest().authenticated()`                            | 그 외 **모든 요청은 인증된 사용자만 접근 가능**하도록 강제합니다.                                                                                       |
| `formLogin(AbstractHttpConfigurer::disable)`               | 기본 폼 로그인 화면과 `UsernamePasswordAuthenticationFilter`를 **비활성화**합니다. 로그인은 `AuthService`에서 직접 처리합니다.                              |
| `httpBasic(AbstractHttpConfigurer::disable)`               | 기본 HTTP Basic 인증을 **비활성화**합니다.                                                                                                |
| `.authenticationEntryPoint(...)`                           | **인증되지 않은 사용자**가 보호된 리소스에 접근할 때 호출됩니다. `401 Unauthorized`와 `UNAUTHORIZED_ACCESS` JSON을 응답합니다.                                 |
| `.accessDeniedHandler(...)`                                | 로그인은 했지만 **권한이 부족한 사용자**(예: 일반 사용자가 관리자 API 호출)에게 `403 Forbidden`과 `ACCESS_DENIED` JSON을 응답합니다.                               |

**@Bean 메소드**

| 코드                                                          | 설명                                                                                                            |
|-------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------|
| `sessionAuthenticationStrategy(SessionRegistry)`            | 로그인 직후 수행할 **세션 처리 3단계**를 묶은 전략입니다. 동시 로그인 제한 → 세션 ID 변경 → 세션 등록 순서로 실행됩니다. `AuthService.login()`에서 직접 호출합니다. |
| `securityContextRepository()`                               | `HttpSessionSecurityContextRepository`를 생성하여, **인증된 사용자 정보를 HTTP 세션에 저장하고 세션에서 로드**하는 데 사용됩니다.                |
| `authenticationManager(AuthenticationConfiguration config)` | 인증을 처리하는 `AuthenticationManager` 빈을 제공합니다. 로그인 시 이메일·비밀번호 검증에 사용됩니다.                                          |
| `passwordEncoder()`                                         | 비밀번호를 암호화하기 위한 `PasswordEncoder`로 `BCryptPasswordEncoder`를 사용하도록 설정합니다.                                       |

**동시 로그인 제한과 `maximumSessions(1)`**

"한 계정은 한 기기에서만 로그인할 수 있다"는 규칙을 **동시 세션 제어(Concurrent Session Control)** 라고 합니다. Spring Security에서 이 기능을
켜는 가장 흔한 방법은 `sessionManagement()`에 `maximumSessions()`를 설정하는 것입니다.

```java
.sessionManagement(session ->session
        .

maximumSessions(1)                // 계정당 동시에 유지할 수 있는 세션 수
        .

maxSessionsPreventsLogin(false)   // 초과 시 동작 (false: 기존 세션 만료, true: 새 로그인 거부)
)
```

| 설정                                | 의미                                                           |
|-----------------------------------|--------------------------------------------------------------|
| `maximumSessions(1)`              | 같은 사용자가 동시에 가질 수 있는 세션을 **1개로 제한**합니다.                       |
| `maxSessionsPreventsLogin(false)` | 제한을 넘으면 **가장 오래된 세션을 만료**시키고 새 로그인을 허용합니다. (나중에 로그인한 기기가 이김) |
| `maxSessionsPreventsLogin(true)`  | 제한을 넘으면 **새 로그인을 거부**합니다. (먼저 로그인한 기기가 이김)                   |

이렇게 설정하면 Spring Security는 내부적으로 다음 부품을 만들어 연결합니다.

- **`SessionRegistry`**: "어떤 사용자가 어떤 세션들을 가지고 있는지"를 기록하는 장부입니다.
- **`ConcurrentSessionControlAuthenticationStrategy`**: 로그인 직후 장부를 보고, 세션 수가 초과하면 가장 오래된 세션에 **만료 표시**를 합니다.
- **`ConcurrentSessionFilter`**: 요청마다 세션에 만료 표시가 있는지 확인하고, 있으면 로그아웃시킵니다.

<aside>
💡

**이 프로젝트에서 `maximumSessions(1)`을 쓰지 않는 이유**

`maximumSessions(1)`의 동시 세션 검사는 Spring Security의 **로그인 필터**(`UsernamePasswordAuthenticationFilter`)가 로그인을 처리할
때 실행됩니다. 이 프로젝트처럼 `formLogin`을 끄고 `AuthService`에서 직접 인증하면 로그인 필터를 거치지 않으므로, 설정만 있고 아무 동작도 하지 않습니다. 또
기본 `SessionRegistry`는 서버 메모리에 장부를 두기 때문에 서버가 여러 대면 서로의 세션을 모릅니다.

그래서 위 코드에서는 같은 부품을 직접 조립합니다. `MAXIMUM_SESSIONS`와 `setExceptionIfMaximumExceeded(false)`가 각각 `maximumSessions(1)`,
`maxSessionsPreventsLogin(false)`에 해당하고, `ConcurrentSessionFilter`는 `addFilter()`로 직접 등록합니다. 자세한 내용은 아래 심화 섹션에서 다룹니다.

</aside>

이 설정은 다음과 같은 보안 정책을 구현합니다.

1. **인증 방식**: 세션을 사용하여 사용자의 인증 상태를 유지합니다. (`HttpSessionSecurityContextRepository`)
2. **동시성 제어**: 한 계정은 한 기기에서만 로그인할 수 있으며, 새 로그인이 발생하면 이전 세션은 만료됩니다. (`sessionAuthenticationStrategy`,
   `ConcurrentSessionFilter`)
3. **API 특화**: 폼 로그인 및 HTTP Basic 인증은 비활성화하고, 인증 실패 시 사용자 정의 JSON 응답을 반환합니다.
4. **권한 부여**: 회원가입·로그인을 제외한 모든 요청은 반드시 인증을 거쳐야 하며, `/api/auth/admin/**`은 관리자만 호출할 수 있습니다. (관리자 회원가입 제외)

### **AuthService (인증 서비스)**

```java

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final SecurityContextRepository securityContextRepository;
    private final UserSessionManager userSessionManager;

    @Transactional
    public void register(RegisterRequest request) {
        saveUser(request, Role.USER);
    }

    @Transactional
    public void registerAdmin(RegisterRequest request) {
        saveUser(request, Role.ADMIN);
    }

    public LoginResponse login(LoginRequest loginRequest, HttpServletRequest request,
                               HttpServletResponse response) {
        Authentication authentication = authenticate(loginRequest);

        sessionAuthenticationStrategy.onAuthentication(authentication, request, response);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        return LoginResponse.from((CustomUserDetails) authentication.getPrincipal());
    }

    @Transactional(readOnly = true)
    public void forceLogout(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

        userSessionManager.logoutAll(user.getEmail());
    }

    private void saveUser(RegisterRequest request, Role role) {
        userRepository.save(User.builder()
                .name(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .gender(request.getGender())
                .role(role)
                .build());
    }

    private Authentication authenticate(LoginRequest loginRequest) {
        try {
            return authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getEmail(),
                            loginRequest.getPassword()
                    )
            );
        } catch (AuthenticationException e) {
            throw new DomainException(DomainExceptionCode.LOGIN_FAILED);
        }
    }

}
```

`AuthService`는 사용자 로그인 및 로그아웃 비즈니스 로직을 처리합니다.

- **`login()` 메서드:** `formLogin`을 껐기 때문에, 원래 `UsernamePasswordAuthenticationFilter`가 해주던 일을 **같은 순서로** 직접 수행합니다.

  **① 인증 (`authenticate`)**

    - **`UsernamePasswordAuthenticationToken`**: 사용자가 제출한 이메일(`Principal` 역할)과 비밀번호(`Credentials` 역할)를 담는
      `Authentication` 객체(인증 토큰)를 생성합니다. 이 토큰은 아직 인증되지 않은 상태입니다.
    - **`authenticationManager.authenticate(...)`**: 이 토큰을 `AuthenticationManager`에게 전달하여 실제 인증을 수행하도록 요청합니다.
        - `DaoAuthenticationProvider`가 `UserDetailsService`로 사용자를 조회하고, `PasswordEncoder`로 비밀번호를 비교합니다.
        - **인증에 성공하면** `CustomUserDetails`와 권한 정보가 담긴 **완전히 인증된** `Authentication` 객체를 반환합니다.
        - **인증에 실패하면** `AuthenticationException`이 발생합니다. 그대로 두면 전역 예외 처리기에서 500으로 처리되므로, `LOGIN_FAILED`(401)로 바꿔서 던집니다.
          이메일이 없는 경우와 비밀번호가 틀린 경우를 같은 메시지로 응답해야 가입 여부가 노출되지 않습니다.

  **② 세션 처리 (`sessionAuthenticationStrategy.onAuthentication`)**

    - `SecurityConfig`에서 만든 전략이 **동시 로그인 제한 → 세션 ID 변경 → 세션 등록**을 순서대로 수행합니다.
    - 이 호출이 빠지면 `maximumSessions` 설정이 있어도 동시 로그인 제한이 동작하지 않고, 로그인 전후의 세션 ID가 같아서 **세션 고정 공격**에 노출됩니다.

  **③ SecurityContext 설정 및 저장**

    - **`SecurityContextHolder.createEmptyContext()`**: 새로운 **`SecurityContext`** 객체를 생성합니다.
    - **`context.setAuthentication(authentication)`**: 인증 성공으로 얻은 `Authentication` 객체를 설정합니다.
    - **`SecurityContextHolder.setContext(context)`**: **현재 실행 중인 스레드**에 이 `SecurityContext`를 바인딩합니다.
    - **`securityContextRepository.saveContext(...)`**: `SecurityContext`를 **HTTP 세션에 저장**합니다. Spring Session이 이 세션을
      Redis에 저장하고, 이후 요청부터는 어느 서버든 Redis에서 이 컨텍스트를 불러와 인증 상태를 유지합니다.
    - 세션 ID 변경(②) 뒤에 저장(③)해야 새 세션 ID에 인증 정보가 저장됩니다.

- **`@Transactional`을 붙이지 않은 이유:** 로그인은 조회만 합니다. 트랜잭션을 걸면 BCrypt 비밀번호 비교(수십~수백 ms) 동안 DB 커넥션을 쥐고 있게 됩니다.
- **`register()` / `registerAdmin()`:** 둘 다 `saveUser()`로 저장하고 역할(`USER` / `ADMIN`)만 다릅니다.

### **AuthController** (인증 컨트롤러)

JSON 형태의 응답을 반환하는 `@RestController`를 사용하여 다양한 API 엔드포인트를 정의합니다. 이 컨트롤러들은 Spring Security의 권한 부여 규칙에 따라 접근이 제한됩니다.

```java

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ApiResponse.ok();
    }

    @PostMapping("/admin/register")
    public ApiResponse<Void> registerAdmin(@Valid @RequestBody RegisterRequest request) {
        authService.registerAdmin(request);
        return ApiResponse.ok();
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest,
                                            HttpServletRequest request, HttpServletResponse response) {
        LoginResponse loginResponse = authService.login(loginRequest, request, response);
        return ApiResponse.ok(loginResponse);
    }

    @GetMapping("/status")
    public ApiResponse<LoginResponse> checkStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ApiResponse.ok(LoginResponse.from(userDetails));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response,
                                    Authentication authentication) {
        logoutHandler.logout(request, response, authentication);
        return ApiResponse.ok();
    }

    @PostMapping("/admin/users/{userId}/logout")
    public ApiResponse<Void> forceLogout(@PathVariable Long userId) {
        authService.forceLogout(userId);
        return ApiResponse.ok();
    }

}
```

| 엔드포인트                           | 인증 필요 | 설명                        |
|---------------------------------|-------|---------------------------|
| `POST /api/auth/register`       | X     | 회원가입                      |
| `POST /api/auth/admin/register` | X     | 관리자 회원가입                  |
| `POST /api/auth/login`          | X     | 로그인. 같은 계정의 기존 세션은 만료됩니다. |
| `GET /api/auth/status`          | O     | 현재 로그인 정보 조회              |
| `POST /api/auth/logout`         | O     | 현재 기기 로그아웃                |
| `POST /api/auth/admin/users/{userId}/logout` | O (관리자) | 특정 사용자 강제 로그아웃 |

- **`@AuthenticationPrincipal CustomUserDetails`**: `SecurityContext`에 있는 로그인 사용자를 바로 주입받습니다. 이전 코드는
  `principal.getClass().getMethod("getUserId").invoke(...)`처럼 리플렉션으로 값을 꺼냈는데, 타입이 정해져 있으므로 그럴 필요가 없습니다.
- **`/status`에서 로그인 여부를 직접 검사하지 않는 이유**: `/api/auth/status`는 이제 인증이 필요한 경로입니다. 로그인하지 않은 요청은 컨트롤러에 도달하기 전에 시큐리티 필터가 401로
  막습니다.
- **로그아웃은 `POST`**: 상태를 바꾸는 요청을 `GET`으로 만들면 링크 미리보기나 `<img src="/api/auth/logout">` 한 줄만으로도 로그아웃이 일어날 수 있습니다.
- **`SecurityContextLogoutHandler`**: 세션 무효화와 `SecurityContext` 정리를 Spring Security가 제공하는 방식 그대로 수행합니다.

---

## 강제 로그아웃과 동시 로그인 제한 구현하기

`FindByIndexNameSessionRepository`와 `SpringSessionBackedSessionRegistry`를 사용합니다. 이 주제를 다루는 이유는 세 가지입니다.

**1. 도입부에서 한 약속을 지키기 위해서입니다.**

도입부는 **즉시 로그아웃, 비밀번호 변경 시 다른 기기 로그아웃, 1계정 1기기**를 세션 + Redis를 선택한 핵심 이유로 제시했습니다. 이 섹션에서는 그중 **1계정 1기기**와
**즉시 로그아웃**을 실제 코드로 구현해서, "왜 세션 + Redis인가"라는 질문에 끝까지 답합니다.

**2. `maximumSessions(1)`만으로는 분산 환경에서 동작하지 않습니다.**

`maximumSessions(1)`은 기본적으로 `SessionRegistryImpl`을 사용하는데, 이 레지스트리는 **각 서버의 메모리**에 "누가 어떤 세션을 가졌는지"를 기록합니다. 그래서 서버 A와 서버
B는 서로의 세션을 모릅니다.

```
사용자 ──로그인(기기1)──▶ 서버 A  SessionRegistryImpl(A 메모리): {user → [세션1]}
사용자 ──로그인(기기2)──▶ 서버 B  SessionRegistryImpl(B 메모리): {user → [세션2]}
                                  → B는 세션1을 모르므로 기기1을 만료시키지 못함
```

세션 자체는 Redis로 옮겼는데 세션 **목록**은 여전히 서버 메모리에 있는 셈입니다. 문서가 해결하려던 분산 환경 문제가 여기서 다시 생깁니다.

**3. 직접 로그인하면 세션 전략이 호출되지 않습니다.**

동시 세션 제어는 `SessionAuthenticationStrategy`가 **로그인 필터 흐름 안에서** 호출될 때 적용됩니다. `AuthService`에서
`authenticationManager.authenticate()`로 직접 인증하면 이 전략이 호출되지 않습니다. 같은 이유로 **세션 고정 공격을 막기 위한 세션 ID 변경**도 일어나지 않습니다.

<aside>
⚠️

**세션 고정(Session Fixation) 공격이란?**

공격자가 미리 받아 둔 세션 ID를 피해자에게 심어 두고(예: 링크에 세션 ID 포함), 피해자가 그 세션으로 로그인하면 공격자도 같은 세션 ID로 로그인 상태를 얻는 공격입니다. 로그인 성공 시점에 세션 ID를
새로 바꾸면 공격자가 알던 ID는 쓸모가 없어집니다.

</aside>

### 해결 구조

| 문제                      | 해결                                                                            |
|-------------------------|-------------------------------------------------------------------------------|
| 세션 목록이 서버 메모리에 있음       | `SpringSessionBackedSessionRegistry`: 세션 목록을 **Redis 인덱스**에서 조회               |
| 사용자별로 세션을 찾을 수 없음       | `@EnableRedisIndexedHttpSession`: 세션을 저장할 때 **사용자 이메일 → 세션 ID 목록** 인덱스를 함께 저장 |
| 직접 로그인 시 세션 전략이 호출되지 않음 | `SessionAuthenticationStrategy` 빈을 만들고 `AuthService.login()`에서 **직접 호출**      |
| 만료된 세션이 계속 요청을 보냄       | `ConcurrentSessionFilter`: 요청마다 만료 여부를 확인하고 로그아웃 처리                           |
| 강제 로그아웃                 | `UserSessionManager`: 인덱스로 사용자의 세션을 찾아 **Redis에서 삭제**. 관리자 API(`/api/auth/admin/users/{userId}/logout`)에서 호출 |

### Redis에는 무엇이 저장될까?

`@EnableRedisIndexedHttpSession`을 사용하면 로그인 후 Redis에 다음과 같은 키가 생깁니다.

```bash
# 세션 본문 (SecurityContext 등 세션 속성)
spring:session:sessions:{세션ID}

# 사용자 인덱스: 이메일 → 이 사용자의 세션 ID 목록 (Set)
spring:session:index:org.springframework.session.FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME:{이메일}
```

인덱스의 키 이름(이메일)은 세션에 저장된 `SecurityContext`의 `authentication.getName()`에서 자동으로 추출됩니다. 따로 코드를 작성할 필요가 없습니다.

```bash
# 직접 확인해 보기
redis-cli smembers "spring:session:index:org.springframework.session.FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME:user@example.com"
```

### 1계정 1기기: 동시 로그인 제한

`AuthService.login()`에서 호출하는 `sessionAuthenticationStrategy`의 첫 단계인 `ConcurrentSessionControlAuthenticationStrategy`가
담당합니다.

```
기기1 ──로그인──▶ 서버 A
                  Redis 인덱스: user → [세션1]

기기2 ──로그인──▶ 서버 B
                  ① SpringSessionBackedSessionRegistry가 Redis 인덱스 조회 → [세션1] 발견
                  ② 최대 1개 초과 → 가장 오래된 세션1에 "만료" 표시 (Redis에 저장)
                  ③ 세션2 발급
                  Redis 인덱스: user → [세션1(만료 표시), 세션2]

기기1 ──요청──▶ 서버 A
                  ConcurrentSessionFilter가 세션1의 만료 표시 확인
                  → 로그아웃 처리 후 401 SESSION_EXPIRED 응답
```

- 서버 B가 서버 A에서 만든 세션을 찾을 수 있는 이유는 레지스트리가 서버 메모리가 아니라 **Redis 인덱스**를 보기 때문입니다.
- 기존 세션을 바로 삭제하지 않고 **만료 표시**만 하는 이유는, 밀려난 기기에 "다른 기기에서 로그인했다"는 구체적인 이유를 알려주기 위해서입니다. 삭제하면 일반적인 401과 구분할 수 없습니다.
- `setExceptionIfMaximumExceeded(false)`는 "새 로그인을 허용하고 기존 세션을 만료"시킵니다. `true`로 바꾸면 반대로 **새 로그인을 거부**합니다.

<aside>
💡

`ConcurrentSessionFilter`는 요청마다 Redis에서 세션 정보를 한 번 더 조회합니다. 요청당 Redis 조회가 1회 늘어나는 비용이 있다는 점을 알아 두세요.

</aside>

### 즉시 로그아웃: UserSessionManager

강제 로그아웃은 도입부에서 말한 대로 **Redis에서 해당 세션 키를 삭제**하는 것으로 끝납니다. `FindByIndexNameSessionRepository`의 `findByPrincipalName()`으로
사용자의 세션을 찾고 `deleteById()`로 지웁니다.

```java

@Component
@RequiredArgsConstructor
public class UserSessionManager {

    private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

    public void logoutAll(String email) {
        sessionRepository.findByPrincipalName(email).keySet()
                .forEach(sessionRepository::deleteById);
    }

}
```

- 세션이 어느 서버에서 만들어졌든 Redis 하나만 보면 되므로, **삭제 직후 모든 서버에서** 해당 세션은 인증되지 않습니다.
- 이 메서드는 아래의 [특정 유저 강제 로그아웃](#특정-유저-강제-로그아웃) API에서 사용합니다.

<aside>
💡

`deleteById()` 직후 `redis-cli`로 보면 `spring:session:sessions:{세션ID}` 키가 아직 남아 있습니다. `RedisIndexedSessionRepository`는 세션 삭제
이벤트(`SessionDeletedEvent`)에 세션 정보를 실어 보내기 위해 **만료 처리한 세션을 5분 동안 보관**합니다. 이 키로 요청하면 만료된 세션으로 취급되어 401이 응답됩니다.

</aside>

### 관리자 회원가입

사용자에게 **역할(USER / ADMIN)** 을 부여하고, 관리자 계정을 만드는 방법을 추가합니다.

#### 1. 사용자 역할 추가

```java
public enum Role {
    USER,
    ADMIN,
    ;
}
```

```sql
-- src/main/resources/db/migration/V2__add_user_role.sql
ALTER TABLE user
    ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '권한' AFTER gender;
```

```java
public class User extends BaseEntity {

    // ...

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    Role role;
}
```

- 기존 회원은 `DEFAULT 'USER'`로 모두 일반 사용자가 됩니다.
- `CustomUserDetails.getAuthorities()`는 이 값에 `ROLE_`을 붙여 `ROLE_USER` 또는 `ROLE_ADMIN` 권한을 만듭니다.

#### 2. 관리자 회원가입

`/api/auth/admin/register`로 요청하면 `ADMIN` 역할로 가입됩니다. 요청 본문은 일반 회원가입과 같습니다.

```java
// AuthController
@PostMapping("/admin/register")
public ApiResponse<Void> registerAdmin(@Valid @RequestBody RegisterRequest request) {
    authService.registerAdmin(request);
    return ApiResponse.ok();
}
```

```java
// AuthService
@Transactional
public void registerAdmin(RegisterRequest request) {
    saveUser(request, Role.ADMIN);
}
```

### 특정 유저 강제 로그아웃

"계정이 도용된 것 같다는 신고가 들어오면 그 사용자를 즉시 로그아웃시켜 주세요."라는 요구사항을 관리자 API로 구현합니다. 위에서 만든 `UserSessionManager`를 사용합니다.

```java
// AuthController
@PostMapping("/admin/users/{userId}/logout")
public ApiResponse<Void> forceLogout(@PathVariable Long userId) {
    authService.forceLogout(userId);
    return ApiResponse.ok();
}
```

```java
// AuthService
@Transactional(readOnly = true)
public void forceLogout(Long userId) {
    User user = userRepository.findById(userId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

    userSessionManager.logoutAll(user.getEmail());
}
```

```
관리자 ──POST /api/auth/admin/users/5/logout──▶ 서버 A
                                                 ① hasRole("ADMIN") 검사 (아니면 403 ACCESS_DENIED)
                                                 ② userId 5 → 이메일 조회
                                                 ③ Redis 인덱스에서 이메일로 세션 목록 조회 → 전부 삭제

사용자 ──요청──▶ 서버 B  Redis에 세션 없음 → 401 UNAUTHORIZED_ACCESS
```

- 권한 검사는 `SecurityConfig`의 `.requestMatchers("/api/auth/admin/**").hasRole("ADMIN")`이 담당합니다. 컨트롤러에는 권한 검사 코드가 없습니다.
- 관리자 회원가입(`/api/auth/admin/register`)도 `/api/auth/admin/**`에 속하지만, 그보다 먼저 검사하는 `SECURITY_EXCLUDE_PATHS`에 들어 있으므로 인증 없이 호출할 수 있습니다.
- 경로는 `userId`로 받지만, Redis 인덱스는 **이메일**(`authentication.getName()`)로 저장되어 있으므로 DB에서 이메일을 조회한 뒤 세션을 찾습니다.

### 세션에 비밀번호를 저장하지 않기

세션에는 `SecurityContext`가 통째로 저장되고, 그 안에 `CustomUserDetails`가 들어 있습니다. `CustomUserDetails`가 비밀번호 해시를 들고 있으면 **Redis에 모든
사용자의 비밀번호 해시가 쌓입니다.**

```java
public class CustomUserDetails implements UserDetails, CredentialsContainer, Serializable {

    private String password;  // final 제거

    @Override
    public void eraseCredentials() {
        this.password = null;
    }
}
```

`CredentialsContainer`를 구현하면 `ProviderManager`가 인증 성공 직후 `eraseCredentials()`를 호출해 비밀번호를 지웁니다. 인증은 이미 끝났으므로 이후에는 비밀번호가
필요하지 않습니다.

<aside>
⚠️

**운영 환경(AWS ElastiCache 등)에서 주의할 점**

`@EnableRedisIndexedHttpSession`은 세션 만료 이벤트를 받기 위해 시작 시 Redis에 `CONFIG SET notify-keyspace-events` 명령을 보냅니다.
ElastiCache처럼 `CONFIG` 명령을 막아 둔 관리형 Redis에서는 애플리케이션이 시작되지 않습니다. 이때는 Redis 파라미터 그룹에서 `notify-keyspace-events`를 직접 설정하고,
애플리케이션에서는 아래 빈으로 `CONFIG` 명령을 끕니다.

```java

@Bean
public ConfigureRedisAction configureRedisAction() {
    return ConfigureRedisAction.NO_OP;
}
```

</aside>

---

## 애플리케이션 실행 및 테스트

Spring Security와 Spring Session을 Redis와 연동하여 구현한 사용자 인증 시스템의 동작을 확인합니다.

### 테스트 시나리오

애플리케이션을 실행한 후, `curl`, Postman, Insomnia 같은 HTTP 클라이언트로 각 API를 호출하고 예상된 응답을 확인합니다. 아래 예시는 `curl`을 사용합니다.

**사전 준비:**

1. Redis 서버 실행:

    ```bash
    docker run --name redis-server -p 6379:6379 -d redis
    ```

2. **스프링 부트 애플리케이션 실행:** 분산 환경을 확인하기 위해 **서버를 두 대(8080, 8081)** 띄웁니다.

    ```bash
   chmod +x gradlew # 권한 부여
   
    ./gradlew bootJar
    java -jar build/libs/example-part-3-0.0.1-SNAPSHOT.jar --server.port=8080
    java -jar build/libs/example-part-3-0.0.1-SNAPSHOT.jar --server.port=8081   # 다른 터미널에서
    ```

   IDE에서 실행한다면 `ExamplePart3Application`의 실행 구성을 복사해 `--server.port=8081` 인자를 추가합니다.

3. 테스트 계정 생성:

    ```bash
    curl -X POST http://localhost:8080/api/auth/register \
      -H "Content-Type: application/json" \
      -d '{"name":"홍길동","phone":"010-1234-5678","email":"user@example.com","password":"password","gender":"MALE"}'
    ```

<aside>
💡

Spring Session이 발급하는 세션 쿠키의 이름은 `JSESSIONID`가 아니라 **`SESSION`**입니다. 값은 세션 ID를 Base64로 인코딩한 문자열입니다.

</aside>

### 사용자 로그인 및 세션 확인

**요청:** 기기 1이 서버 A(8080)에 로그인합니다.

```bash
curl -i -c device1.txt -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"password"}'
```

- `-c device1.txt`: 서버로부터 받은 `SESSION` 쿠키를 파일에 저장합니다. 이후 요청에서 `-b device1.txt`로 이 쿠키를 보냅니다.

**예상 결과:** 200 OK 응답과 함께 로그인한 사용자 정보를 반환합니다. 응답 헤더에서 `Set-Cookie: SESSION=...`을 확인할 수 있습니다.

```json
{
  "data": {
    "userId": 1,
    "email": "user@example.com"
  }
}
```

비밀번호가 틀리면 `401`과 함께 `LOGIN_FAILED`가 응답됩니다.

### 현재 인증 정보 확인 (다른 서버에서)

**요청:** 서버 A에서 받은 쿠키로 **서버 B(8081)**에 요청합니다.

```bash
curl -b device1.txt http://localhost:8081/api/auth/status
```

**예상 결과:** 200 OK. 세션이 Redis에 있으므로 다른 서버에서도 로그인이 유지됩니다.

```json
{
  "data": {
    "userId": 1,
    "email": "user@example.com"
  }
}
```

### 동시 로그인 제한 확인

**요청:** 기기 2가 **서버 B(8081)**에 같은 계정으로 로그인한 뒤, 기기 1로 요청합니다.

```bash
curl -c device2.txt -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"password"}'

curl -b device1.txt http://localhost:8080/api/auth/status
```

**예상 결과:** 기기 1은 401과 함께 `SESSION_EXPIRED`를 받습니다. 기기 2의 로그인은 서버 B에서, 기기 1의 요청은 서버 A에서 처리되었지만 Redis 인덱스를 공유하므로 만료가 반영됩니다.

```json
{
  "error": {
    "errorCode": "SESSION_EXPIRED",
    "errorMessage": "다른 기기에서 로그인하여 현재 세션이 만료되었습니다."
  }
}
```

기기 1로 한 번 더 요청하면 세션이 이미 로그아웃 처리되었으므로 `UNAUTHORIZED_ACCESS`가 응답됩니다.

### 관리자 강제 로그아웃 확인

**요청:** 관리자 계정을 만들고 서버 A(8080)에 로그인합니다. 관리자는 일반 사용자와 다른 기기(쿠키 파일)를 사용합니다.

```bash
curl -X POST http://localhost:8080/api/auth/admin/register \
  -H "Content-Type: application/json" \
  -d '{"name":"관리자","phone":"010-0000-0000","email":"admin@example.com","password":"password","gender":"MALE"}'

curl -c admin.txt -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"password"}'
```

**요청:** 일반 사용자가 서버 B(8081)에 로그인한 상태에서, 관리자가 서버 A로 강제 로그아웃을 요청합니다. `{userId}`에는 일반 사용자의 로그인 응답에 있던 `userId`를 넣습니다.

```bash
curl -c user.txt -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"password"}'

curl -b user.txt -X POST http://localhost:8080/api/auth/admin/users/{userId}/logout    # 일반 사용자가 호출 → 403 ACCESS_DENIED
curl -b admin.txt -X POST http://localhost:8080/api/auth/admin/users/{userId}/logout   # 관리자가 호출 → 200

curl -b user.txt http://localhost:8081/api/auth/status   # 401 UNAUTHORIZED_ACCESS
```

**예상 결과:** 강제 로그아웃은 서버 A에서 처리했지만, 서버 B로 요청한 일반 사용자도 즉시 401을 받습니다. 존재하지 않는 `userId`를 넣으면 404 `NOT_FOUND_USER`가 응답됩니다.

```json
{
  "error": {
    "errorCode": "ACCESS_DENIED",
    "errorMessage": "접근 권한이 없습니다."
  }
}
```

### 사용자 로그아웃

현재 세션을 무효화하여 로그아웃합니다.

**요청:**

```bash
curl -b device2.txt -X POST http://localhost:8080/api/auth/logout
```

**예상 결과:** 200 OK 응답을 반환하고, 세션이 무효화되어 더 이상 유효하지 않은 `SESSION` 쿠키가 됩니다.

```json
{}
```

### 로그아웃 후 보호된 API 접근 시도

로그아웃 후 보호된 API에 접근을 다시 시도하여 세션이 성공적으로 만료되었는지 확인합니다.

**요청:**

```bash
curl -b device2.txt http://localhost:8080/api/auth/status
```

**예상 결과:** 401 Unauthorized 응답을 반환합니다. 세션이 무효화되었기 때문에 더 이상 인증된 상태가 아닙니다.

```json
{
  "error": {
    "errorCode": "UNAUTHORIZED_ACCESS",
    "errorMessage": "인증되지 않은 접근입니다."
  }
}
```