# 1일차. **Spring AOP 활용하기**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 로깅이나 보안처럼 여러 비즈니스 로직에 흩어져 있는 **공통 기능(관심사)을 효과적으로 분리하여 관리하는 AOP(관점 지향 프로그래밍) 기술**을 학습합니다. 

먼저 AOP를 구성하는 **Aspect, Pointcut, Advice와 같은 핵심 개념**들의 역할을 이해하고, 이를 바탕으로 실제 서비스 코드에 적용하는 실습을 진행합니다. 특히 **로깅 처리, 예외 핸들링,
그리고 `@Around`를 활용한 성능 측정** 등 실무에서 자주 쓰이는 AOP 활용법을 직접 구현해 볼 것입니다. 최종적으로 이 모든 과정을 통해 기존 코드를 수정하지 않고도 원하는 기능을 깔끔하게 추가하는
AOP의 강력한 장점을 체감하는 것을 목표로 합니다.

</aside>

## **1. Spring AOP: 흩어진 관심사를 하나로 모으는 기술 🧩**

### AOP의 개념과 필요성: 왜 AOP를 사용해야 할까?

AOP(관점 지향 프로그래밍)는 좋은 코드를 만들기 위한 프로그래밍 패러다임 중 하나입니다. 복잡하게 얽혀있는 코드 속에서 공통된 기능을 깔끔하게 분리하여 코드의 가독성과 유지보수성을 높이는 강력한 기술입니다.

**문제 상황: 흩어지고 얽혀있는 코드**

애플리케이션을 개발하다 보면, 여러 비즈니스 로직에서 반복적으로 나타나는 부가 기능들이 있습니다. 대표적으로 **로깅, 트랜잭션 관리, 보안 검증** 등이 있으며, 이를 **횡단 관심사(Cross-Cutting
Concern)**라고 부릅니다.

AOP가 없다면, 이러한 횡단 관심사는 다음과 같이 모든 비즈니스 로직에 흩어져 뒤섞이게 됩니다.

- **AOP가 없는 코드 예시**

    ```java
    @Service
    public class UserService {
        public User findUser(Long id) {
            // --- 횡단 관심사 (로깅) ---
            log.info("findUser 메서드 실행 시작");
            // =========================
    
            // === 핵심 비즈니스 로직 ===
            User user = userRepository.findById(id);
            // ======================
    
            // --- 횡단 관심사 (로깅) ---
            log.info("findUser 메서드 실행 종료");
            // =========================
            return user;
        }
    }
    ```

    ```jsx
    @Service
    public class ProductService {
        public Product findProduct(Long id) {
            // --- 횡단 관심사 (로깅) ---
            log.info("findProduct 메서드 실행 시작"); // 중복 코드
            // =========================
    
            // === 핵심 비즈니스 로직 ===
            Product product = productRepository.findById(id);
            // ======================
    
            // --- 횡단 관심사 (로깅) ---
            log.info("findProduct 메서드 실행 종료"); // 중복 코드
            // =========================
            return product;
        }
    }
    ```

위 코드의 문제점은 명확합니다.

1. **코드 흩어짐 (Code Scattering)**: 로깅 코드가 `UserService`, `ProductService` 등 여러 곳에 흩어져 있습니다. 로그 포맷을 변경하려면 모든 파일을 찾아 수정해야
   합니다.
2. **코드 얽힘 (Code Tangling)**: 핵심 비즈니스 로직과 부가 기능 로직이 한 메서드 안에 뒤섞여 있어, 코드가 복잡해지고 가독성이 떨어집니다.

### 해결책: AOP를 통한 관심사의 분리

AOP는 바로 이 문제를 해결하기 위해 등장했습니다. **횡단 관심사를 별도의 모듈(Aspect)로 빼내고, 핵심 비즈니스 로직은 순수하게 유지**하는 것이 AOP의 핵심 아이디어입니다.

<aside>
💡

연극 무대를 상상해보세요. 배우(핵심 로직)는 연기에만 집중해야 합니다. 만약 배우가 직접 조명을 켜고, 배경 음악을 틀고, 퇴장할 때 막을 내린다면 연극이 엉망이 될 것입니다. AOP는 무대 감독(Aspect)
처럼, 배우가 언제 등장하고 퇴장하는지(Pointcut)를 지켜보다가, 적절한 타이밍에 조명과 음향(Advice)을 틀어주는 역할을 합니다.

</aside>

- **AOP(관점 지향 프로그래밍)란?**
    - **횡단 관심사(Cross-Cutting Concern)**를 **관점(Aspect)**이라는 기준으로 바라보고, 이를 별도의 모듈로 분리하여 프로그래밍하는 패러다임입니다.
- **AOP의 필요성 및 장점**
    - **핵심 로직 분리**: 비즈니스 로직은 오직 자신의 역할에만 집중할 수 있어 코드가 깔끔해집니다.
    - **유지보수성 향상**: 횡단 관심사(로깅, 보안 등)에 대한 수정이 필요할 때, 해당 Aspect 모듈 하나만 수정하면 모든 관련 지점에 일괄적으로 적용됩니다.
    - **재사용성 증가**: 만들어진 Aspect 모듈은 다른 비즈니스 로직에도 손쉽게 재사용할 수 있습니다.

---

## 2. AOP 주요 개념 이해하기

AOP의 네 가지 핵심 요소(Aspect, Advice, JoinPoint, Pointcut)는 연극 무대와 매우 유사합니다. 우리의 **핵심 비즈니스 로직**은 무대 위에서 연기하는 '**배우**'라고 생각하고 각
개념을 살펴보겠습니다.

### Aspect (관점): "누가" (무대 감독 🎬)

- **횡단 관심사**를 모듈화한 클래스입니다. 즉, 로깅, 시간 측정 등 여러 곳에 필요한 부가 기능들을 한데 모아놓은 모듈입니다.
- **역할**: 연극의 '무대 감독'처럼, 배우(핵심 로직)가 연기에만 집중할 수 있도록 조명, 음향과 같은 부가 기능들을 총괄 책임집니다.
- **구현**: 클래스에 `@Aspect`와 `@Component` 어노테이션을 함께 붙여 Spring Bean으로 등록합니다.

    ```java
    @Aspect
    @Component
    public class LoggingAspect {
        // 이 안에 다양한 Advice와 Pointcut이 정의됩니다.
    }
    ```

### Advice (조언): "무엇을, 언제" (지시 사항 📝)

- Aspect(무대 감독)가 수행하는 **실제 동작(부가 기능)**과 **그 동작을 수행할 시점**을 정의한 메서드입니다.
- **종류 및 비유**:
    - `@Before`: 핵심 로직 **실행 전** (배우가 등장하기 전에 조명을 켠다)
    - `@After`: 핵심 로직 **실행 후** (성공/실패 무관) (배우가 퇴장한 후 조명을 끈다)
    - `@AfterReturning`: 핵심 로직이 **정상 실행된 후** (배우가 대사를 성공적으로 마친 후 박수 소리)
    - `@AfterThrowing`: 핵심 로직에서 **예외 발생 후** (배우가 실수를 했을 때 효과음)
    - `@Around`: 핵심 로직 **실행 전과 후 모두** (가장 강력하며, 실행 시간 측정처럼 시작과 끝 모두 필요한 작업에 사용)

### JoinPoint (결합 지점): "어디에 적용 가능한가" (모든 연기 시점 🎭)

- Advice가 **적용될 수 있는 모든 지점**을 의미합니다. Spring AOP에서는 '메서드 실행' 시점이 유일한 JoinPoint입니다.
- **역할**: 연극에서 배우의 등장, 대사, 퇴장 등 무대 감독이 개입할 수 있는 모든 순간과 같습니다. Advice 메서드의 파라미터로 `JoinPoint` 객체를 받으면, 현재 실행 중인 메서드의 이름,
  파라미터 등 풍부한 정보를 얻을 수 있습니다.
- **예제**: 메서드 이름과 파라미터 로깅하기

    ```java
    @Before("execution(* com.example.service..*(..))")
    public void logMethodDetails(JoinPoint joinPoint) {
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        log.info("'{}' 메서드 실행 시작, 파라미터: {}", methodName, args);
    }
    ```

### Pointcut: "정확히 어디에" 적용할지 선별하기 🎯

- 수많은 JoinPoint(모든 메서드 실행) 중에서, Advice를 **정확히 어디에 적용할지 선별**하는 **표현식(일종의 필터링 규칙)**입니다.
- **역할**: 연극 무대 감독의 큐시트처럼, "주인공이 2막 3장에서 등장할 때 조명을 켜라"고 정확히 지정하는 역할을 합니다.

**1. `execution()` - 가장 강력하고 정밀한 지시자**

`execution`은 AOP에서 가장 많이 사용되며, 메서드의 시그니처(리턴 타입, 이름, 파라미터 등)를 기준으로 매우 정밀하게 적용 대상을 선택할 수 있습니다.

- **문법**: `execution([수식어] 리턴타입 [클래스경로.]메서드명(파라미터))`
- **예시**: `execution(* com.example.service..*Service.*(..))`
    - : 모든 리턴 타입
    - `com.example.service..`: `com.example.service` 패키지 및 모든 하위 패키지
    - `Service`: 이름이 `Service`로 끝나는 클래스
    - `.*`: 모든 이름의 메서드
    - `(..)`: 0개 이상의 모든 파라미터
- **장점 (강력함과 비침투성)**:
    - 가장 큰 장점은 **기존 코드를 전혀 수정하지 않고** AOP를 적용할 수 있다는 점입니다. 특정 패키지의 모든 서비스에 로깅 정책을 일괄 적용하는 등, 광범위한 정책을 적용하기에 매우 강력합니다.
- **단점 (코드 변경에 취약함)**:
    - 가장 큰 단점은 Pointcut 표현식이 **문자열**로 이루어져 있어, **리팩토링 시 AOP가 적용되지 않는 문제**가 발생할 수 있다는 점입니다. 예를 들어,
      `com.example.service.ProductService`의 경로를 `com.example.core.ProductService`로 변경하면, 기존 `execution` 표현식은 더 이상 동작하지
      않지만 컴파일 시점에는 아무런 오류가 발생하지 않아 찾기 어려운 버그가 될 수 있습니다.
- **코드 예제**: `service` 패키지 내 모든 메서드 실행 전에 로그 남기기

    ```java
    @Aspect
    @Component
    public class ServiceLoggingAspect {
        // Pointcut: com.example.service 패키지와 그 하위 패키지의 모든 클래스, 모든 메서드를 대상으로 함
        @Before("execution(* com.example.service..*.*(..))")
        public void logBeforeServiceMethods(JoinPoint joinPoint) {
            log.info("[execution] Service 로직 실행 시작: {}", joinPoint.getSignature().toShortString());
        }
    }
    ```

**2. `within()` - 특정 타입(클래스/패키지) 범위 지정**

`within`은 메서드 시그니처는 신경 쓰지 않고, 오직 **타입(클래스 또는 패키지)**을 기준으로 범위를 지정할 때 사용합니다.

- **`execution`과의 차이점**:
    - `execution`은 **메서드 실행**이라는 '행위' 자체에 초점을 맞추지만, `within`은 특정 **타입의 '내부'**라는 공간적 범위에 초점을 맞춥니다.
    - `within(com.example.service.UserService)`는 `UserService` 클래스에 정의된 **모든 메서드**를 대상으로 하지만, 부모 클래스로부터 상속받은 메서드는 포함하지
      않습니다.
- **장점 (간결함)**:
    - 특정 클래스나 패키지 전체에 포괄적인 규칙을 적용하고 싶을 때 `execution`보다 표현식이 간결하고 명확합니다.
- **코드 예제**:

    ```java
    @Aspect
    @Component
    public class ControllerLoggingAspect {
        // Pointcut: com.example.controller 패키지 및 그 하위 패키지(..)에 포함된 모든 타입을 대상으로 함
        @AfterReturning("within(com.example.controller..*)")
        public void logAfterControllerMethods(JoinPoint joinPoint) {
            log.info("[within] API 응답 성공: {}", joinPoint.getSignature().toShortString());
        }
    }
    ```

**3. `@annotation()` - 특정 어노테이션 기준**

개발자가 직접 만든 커스텀 어노테이션이 붙은 메서드에만 AOP를 적용하는 가장 세련된 방법 중 하나입니다.

- **시나리오**: 실행 시간을 측정하고 싶은 특정 메서드에만 `@LogExecutionTime` 어노테이션을 붙여 기능을 활성화하고 싶을 때.
- **장점 (명시성과 리팩토링 안전성)**:
    - `@LogExecutionTime`처럼 어노테이션 자체가 **AOP가 적용됨을 명시**하므로, 코드를 읽는 누구나 부가 기능의 존재를 쉽게 알 수 있습니다.
    - 메서드 이름이나 위치가 변경되어도 어노테이션은 그대로 따라가므로, **리팩토링에 매우 안전**합니다.
- **단점 (침투성)**:
    - 부가 기능을 적용하기 위해 **핵심 로직 코드에 직접 어노테이션을 추가**해야 합니다.
- **코드 예제**:
    1. **커스텀 어노테이션 정의**

        ```java
        @Target(ElementType.METHOD)
        @Retention(RetentionPolicy.RUNTIME)
        public @interface LogExecutionTime {
        }
        ```

    2. **Pointcut 및 Advice 설정**

        ```java
        @Aspect
        @Component
        public class ExecutionTimeAspect {
            @Around("@annotation(com.example.aop.LogExecutionTime)")
            public Object logExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable { 
                // ... 실행 시간 측정 로직 ...
            }
        }
        ```

    3. **메서드에 적용**

        ```java
        @Service
        public class ProductService {
            @LogExecutionTime // 이 메서드에만 실행 시간 측정 AOP가 적용됨
            public void getProducts() { ... }
        }
        ```

### Pointcut 재사용: `@Pointcut` 어노테이션

동일한 Pointcut 표현식을 여러 Advice에서 사용해야 할 경우, `@Pointcut` 어노테이션으로 표현식을 분리하여 재사용할 수 있습니다.

```java

@Aspect
@Component
public class ReusablePointcutAspect {

    // 1. Pointcut을 별도의 메서드로 정의하고 이름을 부여
    @Pointcut("execution(* com.example.service..*(..))")
    private void allServiceMethods() {
    }

    // 2. 이제 Advice에서는 메서드 이름을 참조하여 사용
    @Before("allServiceMethods()")
    public void logBefore() { /* ... */ }

    @After("allServiceMethods()")
    public void logAfter() { /* ... */ }
}
```

이 방식은 Pointcut 표현식을 한 곳에서 중앙 관리할 수 있게 하여 **유지보수성을 크게 향상**시킵니다.

### 언제 무엇을 쓸까?

| **표현식**             | **적용 대상**                 | **주요 사용 사례**                          |
|---------------------|---------------------------|---------------------------------------|
| **`execution()`**   | 특정 **메서드 실행** 시점          | 특정 패키지/메서드의 실행 시점에 대한 세밀한 제어가 필요할 때   |
| **`within()`**      | 특정 **클래스/패키지 내부**의 모든 메서드 | 특정 영역 내 모든 메서드에 대해 포괄적인 동작을 정의할 때     |
| **`@annotation()`** | 특정 **어노테이션**이 붙은 메서드      | 메서드에 맞춤형 부가 기능(로깅, 보안 등)을 선택적으로 적용할 때 |

**결론적으로,** 대부분의 경우 가장 세밀한 제어가 가능한 **`execution`**이 주로 사용됩니다. 특정 클래스나 패키지 전체에 포괄적인 규칙을 적용하고 싶을 때는 **`within`**이 더 간결할 수
있습니다. 특정 기능을 원하는 메서드에만 선택적으로 붙이고 싶을 때는 **`@annotation`** 방식이 가장 유연하고 재사용성이 높습니다.

---

## 3. Spring AOP 설정 및 적용 실습 🛠️

1. `@Aspect` 클래스를 작성하고, 다양한 Advice(`@Before`)와 Pointcut 지시자(`execution`, `within`, `@annotation`)를 설정할 수 있다.
2. `JoinPoint` 객체를 활용하여 실행되는 메서드의 상세 정보(이름, 파라미터)에 접근할 수 있다.
3. Pointcut 표현식에 따라 AOP가 어떻게 다르게 적용되는지 실행 로그를 통해 직접 분석하고 이해할 수 있다.

### 1단계: Aspect 클래스 작성 (`LoggingAspect.java`)

먼저, 공통 부가 기능(로깅)을 담을 `LoggingAspect` 클래스를 작성합니다. 여기에는 여러 종류의 Pointcut이 정의되어, 각기 다른 조건에 따라 로그가 찍히도록 설정합니다.

```java
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    // 1. execution: `api` 패키지 내의 모든 메서드 실행 전에 적용
    @Before("execution(* com.sparta.bootcamp.sparta_java_week_3.domain..api..*(..))")
    public void logBeforeApiExecution() {
        log.info("[API-execution] API 메서드 실행 전 로그");
    }

    // 2. within: `domain` 패키지 내의 모든 메서드 실행 전에 적용
    @Before("within(com.sparta.bootcamp.sparta_java_week_3.domain..*)")
    public void logBeforeWithin() {
        log.info("[within] domain 패키지 내부 메서드 실행 전 로그");
    }

    // 3. @annotation: @Loggable 어노테이션이 붙은 메서드 실행 전에만 적용
    @Before("@annotation(com.sparta.bootcamp.sparta_java_week_3.common.annotation.Loggable)")
    public void logBeforeAnnotation() {
        log.info("[@annotation] @Loggable 어노테이션 적용된 메서드 실행 전 로그");
    }

    // 4. JoinPoint 활용: 메서드의 상세 정보 로깅
    @Before("execution(* com.sparta.bootcamp.sparta_java_week_3.domain..*(..))")
    public void logMethodDetails(JoinPoint joinPoint) {
        log.info("실행된 메서드 이름: {}", joinPoint.getSignature().getName());
        Object[] args = joinPoint.getArgs();
        if (args.length > 0) {
            log.info("전달된 파라미터: {}", args);
        }
    }
}
```

### 2단계: AOP 적용 대상 서비스 작성 (`UserController.java`)

AOP가 적용될 핵심 비즈니스 로직을 작성합니다. `@Loggable` 어노테이션을 특정 메서드에만 붙여 `@annotation` Pointcut의 동작을 확인합니다.

```java

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    @Loggable
    @GetMapping
    public ApiResponse<Page<UserSearchResponse>> findAll() {
        return ApiResponse.success(userService.searchUser());
    }

    @GetMapping("/{userId}")
    public ApiResponse<UserResponse> findById(@PathVariable Long userId) {
        return ApiResponse.success(userService.getUserById(userId));
    }
}
```

### 3단계: 실행 결과 로그 분석하기

위 코드를 실행하고 각기 다른 서비스를 호출했을 때, 어떤 로그가 찍히는지 분석하며 Pointcut의 동작을 이해합니다.

**시나리오 1: `findById(@PathVariable Long userId)`** **호출 시**

`findById` 메서드는 `@Loggable` 어노테이션이 없습니다.

- **예상 결과 로그**:

    ```java
    [API-execution] API 메서드 실행 전 로그
    [within] domain 패키지 내부 메서드 실행 전 로그
    [JoinPoint 활용] 실행된 메서드 이름: findById
    [JoinPoint 활용] 전달된 파라미터: 1
    [within] domain 패키지 내부 메서드 실행 전 로그
    [JoinPoint 활용] 실행된 메서드 이름: getUserById
    [JoinPoint 활용] 전달된 파라미터: 1
    ```

- **분석**:
    - `"execution(* com.sparta.bootcamp.java_2_example.domain..controller..*(..))"` 조건에 부합하므로 `[API-execution]` 로그가
      찍힙니다.
    - `within(domain..*)` 조건에 부합하므로 `[within]` 로그가 찍힙니다.
    - `execution(domain..*(..))` 조건에 부합하므로 메서드 상세 정보(`getProductByName`, `[노트북]`) 로그가 찍힙니다.
    - **`@annotation(Loggable)` 조건에는 부합하지 않으므로** `[@annotation]` 로그는 찍히지 않습니다.

**시나리오 2: `findAll()` 호출 시**
`findAll()` 메서드에는 `@Loggable` 어노테이션이 붙어있습니다.

- **예상 결과 로그**:

    ```java
    [@annotation] @Loggable 어노테이션 적용된 메서드 실행 전 로그
    [API-execution] API 메서드 실행 전 로그
    [within] domain 패키지 내부 메서드 실행 전 로그
    [JoinPoint 활용] 실행된 메서드 이름: findAll
    [within] domain 패키지 내부 메서드 실행 전 로그
    [JoinPoint 활용] 실행된 메서드 이름: searchUser
    ```

- **분석**:
    - `within`과 `execution` 조건에 모두 부합하여 관련 로그가 찍힙니다.
    - **`@Loggable` 어노테이션이 있으므로**, `@annotation` Pointcut 조건에도 부합하여 `[@annotation]` 로그가 추가로 찍힙니다.

---

## 4. AOP 활용: 예외 처리, 로깅, 실행 시간 측정 📈

AOP의 기본 개념을 배웠으니, 이제 AOP를 활용하여 실제 애플리케이션에서 발생하는 공통 문제들을 얼마나 효율적으로 해결할 수 있는지 알아보겠습니다.

### 예외 로깅: `@AfterThrowing`으로 모든 에러 잡기

- **필요성**: 시스템 운영 중 예외가 발생했을 때, 어떤 메서드에서 어떤 원인으로 에러가 났는지 기록하는 것은 매우 중요합니다. 하지만 모든 서비스 메서드에 `try-catch`로 로깅 코드를 넣는 것은 코드를
  지저분하게 만들고, 유지보수를 어렵게 합니다. AOP를 사용하면 이 **예외 처리 로직을 한 곳에서 중앙 관리**할 수 있습니다.
- **동작 원리 (`@AfterThrowing`)**:
  `@AfterThrowing` Advice는 Pointcut으로 지정된 메서드에서 **예외가 발생하여 던져졌을(throw) 때**만 동작합니다. `throwing` 속성을 사용하여 발생한 예외 객체를 Advice
  메서드의 파라미터로 직접 전달받을 수 있습니다.
- **코드 예제 (`ExceptionLoggingAspect.java`)**

    ```java
    import lombok.extern.slf4j.Slf4j;
    import org.aspectj.lang.annotation.AfterThrowing;
    import org.aspectj.lang.annotation.Aspect;
    import org.aspectj.lang.annotation.Pointcut;
    import org.springframework.stereotype.Component;
    
    @Slf4j
    @Aspect
    @Component
    public class ExceptionLoggingAspect {
    
      // Pointcut: Service 계층의 모든 메서드를 대상으로 지정
      @Pointcut("execution(* com.sparta.bootcamp.java_2_example.domain..service..*(..))")
      private void allServiceMethods() {
      }
    
      // Advice: serviceMethods Pointcut에서 ServiceException 타입의 예외 발생 시 동작
      @AfterThrowing(pointcut = "allServiceMethods()", throwing = "exception")
      public void logServiceException(ServiceException exception) {
        // "exception"이라는 이름으로 예외 객체를 받아옴
        log.error("Service Layer Exception: Code = [{}], Message = [{}]",
            exception.getCode(), exception.getMessage());
      }
    }
    ```

- **결과**: 이제 어떤 서비스 메서드에서든 `ServiceException`이 발생하면, 위 `logServiceException` 메서드가 자동으로 동작하여 일관된 형식으로 에러 로그를 남깁니다. 서비스
  코드에는 어떠한 로깅 코드도 추가할 필요가 없습니다.

### 실행 시간 측정: `@Around`로 성능 모니터링하기

- **필요성**: 어떤 API나 비즈니스 로직이 느리게 동작하는지 파악하려면 각 메서드의 실행 시간을 측정해야 합니다. AOP를 사용하면, 핵심 로직을 건드리지 않고도 원하는 모든 메서드의 실행 시간을 깔끔하게
  측정하고 모니터링할 수 있습니다.
- **동작 원리 (`@Around`)**:
  `@Around` Advice는 Pointcut으로 지정된 메서드의 **실행 전과 후를 모두 제어**할 수 있는 가장 강력한 Advice입니다. `ProceedingJoinPoint`라는 특별한 객체를 사용하여,
  우리가 원하는 시점에 실제 메서드(`joinPoint.proceed()`)를 직접 실행할 수 있습니다.
- **코드 예제 (`ExecutionTimeAspect.java`)**Java

    ```java
    import lombok.extern.slf4j.Slf4j;
    import org.aspectj.lang.ProceedingJoinPoint;
    import org.aspectj.lang.annotation.Around;
    import org.aspectj.lang.annotation.Aspect;
    import org.aspectj.lang.annotation.Pointcut;
    import org.springframework.stereotype.Component;
    
    @Slf4j
    @Aspect
    @Component
    public class ExecutionTimeAspect {
    
      // Pointcut: Service 계층의 모든 메서드를 대상으로 지정
      @Pointcut("execution(* com.sparta.bootcamp.java_2_example.domain..service..*(..))")
      private void allServiceMethods() {
      }
    
      @Around("allServiceMethods()")
      public Object measureExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        // 1. 메서드 실행 전: 시작 시간 기록
        long startTime = System.currentTimeMillis();
    
        // 2. 실제 타겟 메서드 실행
        Object result = joinPoint.proceed();
    
        // 3. 메서드 실행 후: 종료 시간 기록 및 실행 시간 계산/로깅
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;
        log.info("'{}' 메서드 실행 시간: {}ms", joinPoint.getSignature().toShortString(), executionTime);
    
        // 4. 원래 메서드의 실행 결과를 반환
        return result;
        }
    }
    ```

- **결과**: 이제 모든 서비스 메서드가 호출될 때마다, 자동으로 실행 시간을 측정하여 로그를 남겨주므로, 성능 병목 구간을 쉽게 파악하고 최적화의 근거로 활용할 수 있습니다.

### 주요 활용 사례

- **예외 로깅**: 시스템 전반에서 발생하는 예외를 통합 관리하고, 이메일, Slack 등 알림 시스템과 연동하여 빠른 문제 대응.
- **실행 시간 측정**: API 호출 또는 특정 비즈니스 로직의 실행 속도를 모니터링하여 성능 병목 구간 파악 및 최적화.
- **트랜잭션 관리**: Spring의 `@Transactional` 어노테이션 자체가 AOP를 활용한 가장 대표적이고 강력한 사례입니다.

---

## **5.** 실습: `@Around`를 이용한 로직 처리 시간 측정하기 ⏱️

### 핵심 달성 목표

1. `@Around` Advice와 `ProceedingJoinPoint`의 동작 원리를 이해하고 실제 코드에 적용할 수 있다.
2. AOP를 통해 핵심 비즈니스 로직의 수정 없이, 성능 측정이라는 부가 기능을 깔끔하게 추가할 수 있다.
3. Pointcut 표현식을 사용하여 원하는 적용 대상을 정확하게 지정할 수 있다.

**실습 내용**

- 로직을 처리하는 `PurchaseService` 클래스가 있다고 가정합니다.
- `@Around` Advice는 메서드 실행 전후를 모두 제어하며, `ProceedingJoinPoint`를 통해 원본 메서드를 직접 실행합니다.
- `PurchaseService` 클래스 내 메소드들에 로직 처리 시간을 측정합니다.