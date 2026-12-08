# 2일차. **인메모리 저장소 및 Redis 데이터 타입 활용**

### **이번에 배울 것**

<aside>
❗ 이번 학습은 Redis를 중심으로 한 인메모리 저장소의 개념과 활용을 깊이 있게 다룹니다. 초고속 데이터 액세스를 위한 인메모리 저장소의 원리를 이해하고, 문자열(String), 리스트(List), 집합(Set), 해시(Hash), 정렬된 집합(Sorted Set) 등 Redis의 5가지 핵심 데이터 타입의 구조와 특성을 학습합니다. 또한, 데이터 입력, 조회, 삭제 및 만료 설정과 같은 기본 명령어를 실습하는 동시에, KEYS, FLUSHALL 등의 관리 명령어 사용법을 익힙니다.

</aside>

## **인메모리 저장소**

**인메모리 저장소**는 데이터를 하드 디스크 대신 컴퓨터의 **메모리(RAM)에 직접 저장하는 방식**을 말해요. 일반적인 데이터베이스는 디스크에 데이터를 저장하고 필요할 때마다 읽어오기 때문에 아무래도 속도가
느릴 수밖에 없죠. 하지만 인메모리 저장소는 데이터가 이미 메모리에 있기 때문에 **읽고 쓰는 속도가 엄청나게 빠르다는 장점**이 있어요.

이러한 속도 덕분에 인메모리 저장소는 다음과 같은 상황에서 빛을 발합니다:

- **캐싱**: 자주 찾아보는 데이터를 메모리에 미리 저장해두면, 웹사이트나 앱이 훨씬 빠르게 반응할 수 있어요.
- **세션 관리**: 사용자가 로그인했을 때의 정보나 장바구니 내용 같은 세션 데이터를 메모리에 저장해서 빠르게 처리할 수 있죠.
- **실시간 데이터 처리**: 주식 시세, 게임 랭킹, 실시간 알림처럼 순식간에 변하는 데이터를 바로바로 분석하고 처리하는 데 아주 유용해요.

### 주요 인메모리 저장소 시스템

**1. Redis**

**Redis**는 다양한 데이터 타입을 지원하는 **오픈소스 인메모리 데이터 저장소**예요. 단순히 키(Key)와 값(Value)만 저장하는 것을 넘어, 리스트, 해시, 집합 등 여러 가지 형태로 데이터를 저장하고
다룰 수 있는 만능 재주꾼이죠.

**주요 특징:**

- **다양한 데이터 유형**: 일반적인 문자열은 물론, 여러 개의 값을 순서대로 저장하는 **리스트**, 필드와 값으로 구성된 **해시**, 중복되지 않는 값들의 모임인 **집합(Set)**, 그리고 정렬된 집합(
  Sorted Set)까지 다양한 방식으로 데이터를 저장할 수 있어요.
- **데이터 영속성 옵션**: 메모리에 저장된 데이터가 서버가 꺼지더라도 사라지지 않도록 디스크에 백업하거나 복구할 수 있는 기능을 제공해요. 소중한 데이터는 지켜줘야 하니까요!
- **분산 환경 지원**: **Redis Cluster**를 사용하면 여러 대의 서버에 Redis를 나눠서 배치할 수 있어요. 덕분에 더 많은 데이터를 처리하고, 한 서버에 문제가 생겨도 서비스가 멈추지 않는 *
  *높은 가용성과 확장성**을 확보할 수 있답니다.
- **TTL (Time-to-Live)**: 데이터에 유효 기간을 설정해서 일정 시간이 지나면 자동으로 사라지게 할 수 있어요. 캐싱처럼 임시적인 데이터를 관리할 때 아주 편리하죠.

**활용 사례:**

- **캐싱**: 웹 API의 응답 속도를 확 끌어올려 사용자 경험을 개선해요.
- **세션 관리**: 로그인한 사용자 정보를 효율적으로 관리해서 끊김 없는 서비스를 제공하죠.
- **메시지 큐**: **Pub/Sub(발행/구독)** 기능을 통해 실시간으로 메시지를 주고받는 시스템을 만드는 데 활용돼요.

**장점:**

- 다양한 데이터 타입과 강력한 기능 덕분에 여러 방면으로 활용할 수 있어요.
- 데이터를 영구적으로 보존할 수 있는 선택지를 제공해요.
- 데이터를 읽고 쓰는 속도가 워낙 빨라서 성능이 아주 뛰어나답니다.

**단점:**

- 메모리 사용량이 많아지면 서버 비용이 더 들어갈 수 있어요.
- Memcached에 비해 제공하는 기능이 많다 보니, 처음 배울 때 조금 더 복잡하게 느껴질 수도 있어요.

**2. Memcached**

**Memcached**는 **단순한 키-값 형태의 데이터를 저장하는 데 특화된 가볍고 빠른 분산 캐싱 시스템**이에요. 복잡한 기능보다는 메모리 효율성과 순수한 성능에 집중한 녀석이죠.

**주요 특징:**

- **단순한 데이터 구조**: 오로지 키와 값으로 이루어진 단순한 형태의 데이터(주로 문자열이나 숫자)만 저장할 수 있어요.
- **영속성 없음**: 데이터를 메모리에만 저장하기 때문에, 서버가 재시작되거나 Memcached 프로세스가 종료되면 **데이터가 모두 사라진답니다.** 휘발성 데이터 관리에 최적화되어 있어요.
- **다중 서버 분산 캐싱 지원**: 여러 대의 서버에 Memcached를 분산하여 설치할 수 있어서, 더 많은 데이터를 캐싱하고 시스템의 부하를 효과적으로 분산시킬 수 있어요.

**활용 사례:**

- 웹 애플리케이션에서 사용자 세션 정보를 임시로 캐싱하는 용도.
- 데이터베이스에서 자주 조회되는 결과를 캐싱해서 데이터베이스의 부담을 줄이는 데 사용돼요.

**장점:**

- 구조가 매우 간단하고 사용법이 쉬워요.
- 엄청나게 빠른 성능을 자랑해요.
- 여러 대의 서버에 쉽게 확장하여 시스템 성능을 높일 수 있어요.

**단점:**

- 데이터를 영구적으로 저장할 수 없다는 치명적인 단점이 있어요.
- 지원하는 데이터 유형이 매우 제한적이라 단순한 키-값 캐싱 외에는 사용하기 어려워요.

### Redis와 Memcached 비교

| 특성             | Redis                            | Memcached                |
|----------------|----------------------------------|--------------------------|
| **데이터 유형**     | 문자열, 리스트, 해시, 집합 등 다양한 데이터 구조 지원 | 문자열, 숫자 등 단순한 키-값 형태     |
| **영속성 지원**     | 지원 (Snapshot, AOF 등 백업 옵션 제공)    | 지원하지 않음 (휘발성 데이터)        |
| **분산 환경**      | Redis Cluster로 고가용성과 확장성 확보      | 기본적으로 분산 캐싱을 통해 수평 확장 지원 |
| **성능**         | 매우 빠름                            | 극도로 빠름                   |
| **주요 활용**      | 캐싱, 세션 관리, 메시지 큐, 실시간 분석         | 단순 캐싱, 세션 관리             |
| **메모리 사용 효율성** | 상대적으로 낮음 (다양한 기능 때문)             | 상대적으로 높음 (단순 구조 때문)      |

**Redis와 Memcached 선택 기준**

어떤 인메모리 저장소를 선택할지는 여러분의 필요에 따라 달라져요.

**Redis를 선택해야 하는 경우:**

- **단순한 키-값 저장 그 이상**의 복잡한 데이터 구조를 다루거나, **데이터가 서버 재시작 후에도 사라지지 않아야 할 때** Redis가 답이에요.
- **Pub/Sub (발행/구독)**, **Sorted Set (정렬된 집합)** 같은 특별한 기능이 필요하다면 Redis가 훨씬 강력하답니다.

**Memcached를 선택해야 하는 경우:**

- 오직 **단순한 키-값 형태의 데이터를 캐싱**하는 것이 목적이고, **데이터가 잠시 사라져도 괜찮은 경우**라면 Memcached가 최고의 선택이에요.
- 무엇보다 **메모리 사용 효율성과 극강의 성능**이 최우선이라면 Memcached가 더 적합할 수 있어요.

---

## Redis (with Docker)

!image.png

이 섹션에서는 Docker를 활용하여 Redis를 설치하고, Spring Boot 애플리케이션에서 Redis를 연동하는 방법에 대해 알아볼게요. Docker를 사용하면 복잡한 환경 설정 없이 Redis를 쉽게
배포하고 관리할 수 있답니다.

### Redis 설치 및 기본 설정

**Redis 설치 (Docker 활용):**

가장 쉽고 빠르게 Redis를 설치하는 방법은 Docker를 이용하는 거예요. Docker가 설치되어 있다고 가정하고 아래 명령어를 사용해 Redis 컨테이너를 실행합니다.

Bash

```java
docker run -d --
name redis-server -p 6379:6379--
restart always
redis
```

**명령어 설명:**

- `docker run`: 새로운 Docker 컨테이너를 실행하는 명령어입니다.
- `d`: 컨테이너를 백그라운드(detached mode)에서 실행하여 터미널을 점유하지 않도록 합니다.
- `-name redis-server`: 실행될 컨테이너의 이름을 `redis-server`로 지정합니다. 이 이름으로 컨테이너를 쉽게 식별하고 제어할 수 있어요.
- `p 6379:6379`: 호스트(로컬 컴퓨터)의 6379번 포트를 컨테이너 내부의 6379번 포트에 연결(포트 포워딩)합니다. Redis의 기본 포트가 6379번이므로, 이 포트를 통해 외부에서 Redis에
  접근할 수 있게 됩니다.
- `--restart always` : docker 실행 시, 자동으로 실행 됩니다.
- `redis`: 사용할 Docker 이미지의 이름입니다. Docker Hub에서 공식 Redis 이미지를 다운로드하여 사용해요.

**Redis 컨테이너 실행 확인:**

Redis 컨테이너가 정상적으로 실행되고 있는지 확인하는 명령어입니다.

```java
docker ps

➜  ~
docker ps
CONTAINER ID
IMAGE COMMAND
CREATED STATUS
PORTS NAMES
f99e1b2ea389 mysql:8.0"docker-entrypoint.s…"3
minutes ago
Up 3minutes   0.0.0.0:3306->3306/tcp,[::]:3306->3306/
tcp spring-mysql
fe8fbe6e4de1 redis       "docker-entrypoint.s…"6
minutes ago
Up 6minutes   0.0.0.0:6379->6379/tcp,[::]:6379->6379/
tcp redis-server
```

이 명령어를 실행하면 현재 실행 중인 Docker 컨테이너 목록이 출력될 거예요. `redis-server`라는 이름의 컨테이너가 `Up` 상태로 표시되면 성공적으로 실행된 것입니다.

**Redis CLI 접속:**

실행 중인 Redis 컨테이너 내부에 포함된 Redis CLI(Command Line Interface)에 접속하여 Redis 명령어를 직접 실행해볼 수 있어요.

```java
docker exec -
it redis-
server redis-cli
```

**명령어 설명:**

- `docker exec`: 실행 중인 컨테이너 내부에서 명령어를 실행합니다.
- `it`: 상호 작용(interactive) 모드와 터미널(tty)을 할당하여 CLI 환경처럼 사용할 수 있게 합니다.
- `redis-server`: 명령어를 실행할 컨테이너의 이름입니다.
- `redis-cli`: 컨테이너 내부에서 실행할 Redis CLI 실행 파일입니다.

**기본 명령어 테스트 (Redis CLI에서):**

CLI에 접속한 후 다음 명령어를 입력하여 Redis가 잘 작동하는지 확인해 보세요.

```java
set key1 "value1"
get key1
```

- `set key1 "value1"`: `key1`이라는 키에 `"value1"`이라는 문자열 값을 저장합니다. 성공하면 `OK`가 반환됩니다.
- `get key1`: `key1`에 저장된 값을 조회합니다. `"value1"`이 반환되면 정상적으로 저장되고 조회된 것입니다.

CLI에서 빠져나오려면 `exit`를 입력하거나 `Ctrl+C`를 누르면 됩니다.

### Redis-Spring Boot 설정

Spring Boot 애플리케이션에서 Redis를 연동하여 캐싱, 세션 관리 등 다양한 기능을 활용할 수 있습니다.

**프로젝트 설정**

**Gradle 의존성 추가:**

`build.gradle` 파일의 `dependencies` 블록에 Redis 클라이언트 라이브러리인 Jedis 의존성을 추가합니다. 예제에서는 Jedis를 명시적으로 사용합니다.

```groovy
dependencies {
    // Redis와 통신하기 위한 라이브러리
    implementation 'org.springframework.session:spring-session-data-redis'
    implementation 'org.springframework.boot:spring-boot-starter-data-redis'
}
```

**Redis 설정 (application.properties 또는 application.yml):**

`application.yml` 파일에 Redis 서버 접속 정보를 설정합니다.

```groovy
spring:
data:
redis:
host:
localhost
port: 6379
password: # 비밀번호가 없다면 비워둡니다 .
#
timeout:
1 s
#
database: 0
```

- `host`: Redis 서버가 실행 중인 호스트 IP 또는 도메인입니다. Docker를 로컬에서 실행하고 있다면 `localhost`를 사용합니다.
- `port`: Redis 서버가 리스닝하는 포트입니다. 기본값은 `6379`입니다.
- `password`: Redis 서버에 비밀번호가 설정되어 있다면 여기에 입력합니다. Docker로 실행한 기본 Redis 이미지에는 비밀번호가 설정되어 있지 않으므로 비워두거나 `#`으로 주석 처리해도
  됩니다. (보안상 프로덕션 환경에서는 반드시 비밀번호를 설정해야 합니다.)

**Redis-세션 연동 확인 (`CategoryController.java`):**

Spring Boot 애플리케이션에서 Redis를 세션 스토리지로 사용하도록 설정이 되었습니다. 1일차 카테고리 API를 호출해서 레디스에 저장 되는지 확인해봅시다.

```java

@GetMapping("/caches")
public ApiResponse<List<CategoryResponse>> findAllByCaches(HttpSession httpSession) {
    final String CATEGORY_CACHE_KEY = "cachedCategoriesJson";

    String cachedCategoriesJson = (String) httpSession.getAttribute(CATEGORY_CACHE_KEY);

    if (cachedCategoriesJson == null) {
        List<CategoryResponse> freshCategories = categoryService.findAll();
        httpSession.setAttribute(CATEGORY_CACHE_KEY, JsonUtil.toJson(freshCategories));

        return ApiResponse.ok(freshCategories);
    } else {
        List<CategoryResponse> cachedCategories = JsonUtil.fromJsonList(
                cachedCategoriesJson, CategoryResponse.class
        );
        return ApiResponse.ok(cachedCategories);
    }
}
```

- 레디스 연동이 정상적으로 되었다면 HttpSession를 사용을 하여 세션을 레디스에 저장 할 수 있습니다.
- 클라이언트가 API를 호출하면, **`HttpSession`** 객체를 통해 Redis에 캐시 데이터(`CATEGORY_CACHE_KEY`)가 있는지 확인합니다. 데이터가 없으면 DB에서 조회한 후,
  `httpSession.setAttribute()`를 사용하여 **세션 데이터로 Redis에 저장**합니다.

**Redis 저장소에서 세션 데이터 확인**

```jsx
127.0
.0
.1
:
6379 > KEYS *
1
)
"spring:session:sessions:<SESSION_ID>"
```

- `KEYS *` 명령어를 통해 등록 된 모든 key를 확인 할 있습니다.
- **세션 키 구조:** 세션은 `spring:session:sessions:` 접두사와 고유한 세션 ID로 구성됩니다.

```jsx
127.0
.0
.1
:
6379 > HGETALL
spring:session:sessions:998
c6c56 - 9
cc8 - 4
cf0 - a095 - 47
b362a74553
1
)
"creationTime"
2
)
"1764667373488"
3
)
"maxInactiveInterval"
4
)
"1800"
5
)
"lastAccessedTime"
6
)
"1764667373488"
7
)
"sessionAttr:cachedCategoriesJson"
8
)
"\"[{\\\"id\\\":1,\\\"name\\\":\\\"\xec\xb9\xb4\xed\x85\x8c\xea\xb3\xa0\xeb\xa6\xac 1\\\",\\\"childCategories\\\":[]},{\\\"id\\\":2,\\\"name\\\":\\\"\xec\xb9\xb4\xed\x85\x8c\xea\xb3\xa0\xeb\xa6\xac 2\\\",\\\"childCategories\\\":[]},{\\\"id\\\":3,\\\"name\\\":\\\"\xec\xb9\xb4\xed\x85\x8c\xea\xb3\xa0\xeb\xa6\xac 3\\\",\\\"childCategories\\\":[]}]\""
```

- 스프링 세션에 경우 **저장된 값이 String 타입이 아니기 때문에** String 타입의 값을 조회하는 명령어인 `GET`을 사용할 수 없습니다. Spring Session Data Redis는 세션 데이터를
  Redis의 **Hash 타입**으로 저장합니다.

**(선택 사항) 세션 데이터 직렬화 설정 (SessionConfig.java)**

기본적으로 세션 속성은 **Java 직렬화** 방식으로 저장되어, Redis CLI에서 조회 시 사람이 읽기 어려운 **바이트 스트림** 형태로 출력됩니다.

```jsx
import org

.
springframework.context.annotation.Bean;
import org

.
springframework.context.annotation.Configuration;
import org

.
springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org

.
springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;

@Configuration
@EnableRedisHttpSession // Redis를 세션 저장소로 사용하도록 활성화
public

class SessionConfig {

    @Bean
    public GenericJackson2JsonRedisSerializer

    springSessionDefaultRedisSerializer() {
        // 세션 속성 값을 Java 직렬화 대신 JSON 형태로 저장하도록 설정
        return new GenericJackson2JsonRedisSerializer();
    }
}
```

이 설정 후 새로 생성된 세션의 속성(`sessionAttr:...`) 값은 **JSON 문자열** 형태로 Redis에 저장되어, `HGETALL`로 조회 시 가독성이 훨씬 좋아집니다.

---

## Redis의 주요 데이터 타입

Redis는 단순한 키-값(Key-Value) 저장소를 넘어, 다양한 형태의 **데이터 구조(Data Structures)**를 지원하는 강력한 인메모리 저장소예요. 각 데이터 타입은 특정 시나리오에 최적화되어
있어, Redis를 활용하는 서비스의 성능과 효율성을 극대화할 수 있습니다. 이제 Redis의 주요 데이터 타입들을 상세하게 살펴볼까요?

레디스에 직접 데이터를 저장하고 싶은 경우 StringRedisTemplate와 같은 객체를 DI 받아 직접 데이터를 저장/수정/삭제가 가능합니다. 아래 테스트 코드를 통해 확인해봅시다.

```java

@SpringBootTest
public class RedisDataStructureTest {

    private static final Logger log = LoggerFactory.getLogger(RedisDataStructureTest.class);

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Test
    public void redisBasicTest() {
        redisTemplate.opsForValue().set("myRedisKey", "Hello World!");
        String myRedisValue = redisTemplate.opsForValue().get("myRedisKey");
        log.info("value: {}", myRedisValue);
    }

}
```

### String (문자열)

**특징:**

- **가장 기본적이고 단순한 데이터 타입**으로, 하나의 `Key`에 **문자열** 또는 **숫자** 데이터를 저장해요.
- **최대 512MB**의 데이터를 저장할 수 있어요.
- 단일 값을 저장하고 조회하는 데 최적화되어 있습니다.

**주요 용도:**

- **단순 데이터 캐싱**: 웹 페이지의 특정 부분이나 API 응답 같은 간단한 데이터를 캐싱할 때 사용해요.
- **사용자 세션 정보 관리**: 사용자의 로그인 상태나 세션 ID 같은 정보를 저장하는 데 적합해요.
- **조회수나 클릭 수 같은 카운터 관리**: 숫자를 증가시키거나 감소시키는 연산을 지원해 실시간 카운터로 활용할 수 있어요.

**예제:**

- **데이터 저장:**

    ```java
      @Test
      public void testStringBasicOperations() {
        final String key = "user:123:session";
        final String value = "active";
    
        redisTemplate.opsForValue().set(key, value);
        log.info("저장: Key={}, Value={}", key, value);
    
        String sessionStatus = redisTemplate.opsForValue().get(key);
        log.info("조회된 세션 상태: {}", sessionStatus); // active
    
        assert sessionStatus.equals(value);
      }
    ```

- **카운터 관리:**

    ```java
      @Test
      public void testStringCounterOperations() {
        final String pageViewsKey = "page:views";
        final String likesKey = "item:123:likes";
    
        redisTemplate.delete(pageViewsKey);
        redisTemplate.delete(likesKey);
    
        // 1. 1 증가 (jedis.incr)
        // 키가 없으면 0에서 시작하여 1을 반환합니다.
        Long pageViewsAfterIncr = redisTemplate.opsForValue().increment(pageViewsKey);
        log.info("{}: 1 증가 후: {}", pageViewsKey, pageViewsAfterIncr); // 1
    
        // 2. 1 감소 (jedis.decr)
        Long pageViewsAfterDecr = redisTemplate.opsForValue().decrement(pageViewsKey);
        log.info("{}: 1 감소 후: {}", pageViewsKey, pageViewsAfterDecr); // 0
    
        // 3. 특정 값(5) 증가 (jedis.incrBy)
        Long likesAfterIncrBy = redisTemplate.opsForValue().increment(likesKey, 5);
        log.info("{}: 5 증가 후: {}", likesKey, likesAfterIncrBy); // 5
    
        // 4. 데이터 조회 및 Long 변환
        String pageViewsStr = redisTemplate.opsForValue().get(pageViewsKey);
        long pageViews = Long.parseLong(pageViewsStr);
        log.info("최종 조회된 페이지 뷰 수 (Long 변환): {}", pageViews); // 0
    
        assert pageViews == 0;
        assert redisTemplate.opsForValue().get(likesKey).equals("5");
      }
    ```

!image.png

**활용 사례:**

- 특정 사용자의 로그인 세션 상태(`logged_in`, `active`, `expired` 등)를 저장하고 관리합니다.
- 블로그 게시글의 조회수, 제품의 '좋아요' 수, 웹사이트 방문자 수 등 실시간으로 숫자를 추적하고 업데이트해야 하는 경우에 사용됩니다.

### List (리스트)

**특징:**

- **삽입 순서(Insertion Order)를 유지**하는 데이터 구조예요. 데이터를 넣은 순서대로 저장되고 조회할 수 있어요.
- 양쪽 끝에서 데이터를 넣거나 뺄 수 있어서 **FIFO(선입선출, 큐) 또는 LIFO(후입선출, 스택) 방식**으로 데이터 처리가 가능해요.
- 하나의 `Key` 아래에 여러 개의 `Value`를 저장하며, **리스트 길이에 제한이 없어** 큰 데이터를 처리하는 데도 유용해요.

**주요 용도:**

- **메시지 큐(Message Queue)**: 생산자(Producer)가 메시지를 리스트의 한쪽 끝에 넣고, 소비자(Consumer)가 다른 쪽 끝에서 메시지를 가져가 처리하는 형태로 사용해요.
- **작업 대기열 관리**: 처리해야 할 작업들을 순서대로 쌓아두고 하나씩 꺼내 처리하는 대기열 구현에 적합해요.
- **최근 활동 기록**: 사용자 활동 내역이나 알림 목록처럼 순서가 중요한 데이터를 저장할 때 유용해요.

**예제:**

- **작업 대기열 생성 (LIFO 스택 방식):**

    ```java
    // 1. 작업 대기열 생성 (LIFO 스택 방식 구현 - Head(왼쪽)에 삽입)
    Long listSize = redisTemplate.opsForList().leftPushAll(TASKS_KEY, "Task1", "Task2", "Task3");
    
    // Redis 리스트 상태: [Task3, Task2, Task1]
    log.info("{}: 3개 삽입 후 크기: {}", TASKS_KEY, listSize);
    ```

- **작업 처리 (FIFO 큐 방식):**

    ```java
    // 2. 작업 처리 (FIFO 큐 방식 구현 - Tail(오른쪽)에서 제거)
    String task1 = redisTemplate.opsForList().rightPop(TASKS_KEY);
    log.info("RightPop (Task1 처리): {}", task1); // Task1
    
    String task2 = redisTemplate.opsForList().rightPop(TASKS_KEY);
    log.info("RightPop (Task2 처리): {}", task2); // Task2
    
    // 최종 리스트 상태: [Task3]
    ```

- **최근 메시지 조회:**

    ```java
    // 최근 메시지 조회
    redisTemplate.opsForList().rightPushAll(CHAT_KEY, "Message A", "Message B", "Message C");
    // 리스트 상태: [Message A, Message B, Message C]
    
    // range: 0부터 -1까지 (전체) 조회
    List<String> messages = redisTemplate.opsForList().range(CHAT_KEY, 0, -1);
    log.info("{}: 전체 메시지 조회 결과: {}", CHAT_KEY, messages);
    // 리스트 상태: [Message A, Message B, Message C]
    ```

**활용 사례:**

- 채팅 애플리케이션에서 메시지 기록을 순서대로 저장하고 조회할 때.
- 백그라운드에서 처리해야 할 작업들을 쌓아두는 큐(Queue)를 구현할 때. (예: 이미지 처리, 이메일 발송 작업)
- 웹사이트의 '최근 본 상품' 목록이나 '최근 활동 내역'을 저장할 때.

<aside>
💡

`List` 데이터 타입 예제에서 `private RedisTemplate<String, String> redisTemplate;`를 사용하는 것이 **일반적으로 맞습니다**만, 이는 **Redis List 안에
저장하는 데이터의 타입이 String일 때**를 전제로 합니다.

</aside>

### Set (집합)

**특징:**

- **중복을 허용하지 않는** 데이터 구조예요. 같은 값을 여러 번 추가해도 한 번만 저장돼요.
- 값의 **삽입 순서는 보장하지 않아요.** 저장된 요소들의 순서는 의미가 없습니다.
- **다양한 집합 연산(교집합, 합집합, 차집합)을 지원**하여 여러 집합 간의 관계를 분석하는 데 매우 강력해요.

**주요 용도:**

- **고유 데이터 저장**: 중복 없는 사용자 목록, 이메일 주소 목록 등을 저장할 때 사용해요.
- **태그 관리**: 특정 게시물이나 상품에 붙은 태그들을 저장하고 관리할 때 유용해요.
- **집합 연산 활용**: 두 개 이상의 집합 간의 공통 요소나 차이점을 찾아 사용자 분석, 추천 시스템 등에 활용돼요.

**예제:**

- **고유 사용자 저장:**

    ```java
    // 고유 사용자 저장
    // add: Set에 값을 추가합니다. 중복된 "User1"은 무시됩니다.
    Long addedCount = redisTemplate.opsForSet().add(PARTICIPANTS_KEY, "User1", "User2", "User3", "User1");
    log.info("Participants에 추가된 고유 사용자 수: {}", addedCount); // 3
    
    // members: Set의 모든 멤버(요소)를 조회합니다.
    Set<String> participants = redisTemplate.opsForSet().members(PARTICIPANTS_KEY);
    log.info("{}: 고유 사용자 목록: {}", PARTICIPANTS_KEY, participants); 
    // {"User1", "User2", "User3"} (순서 보장 안됨)
    ```

- **집합 연산:**

    ```java
    // 집합 데이터
    redisTemplate.opsForSet().add(EVENT1_KEY, "User1", "User2", "User4");
    redisTemplate.opsForSet().add(EVENT2_KEY, "User2", "User3", "User4");
    
    // 교집합 구하기
    // intersect: EVENT1과 EVENT2의 공통 멤버를 Set으로 반환합니다.
    Set<String> commonUsers = redisTemplate.opsForSet().intersect(EVENT1_KEY, EVENT2_KEY);
    log.info("교집합 (Common Users): {}", commonUsers); // {"User2", "User4"}
    
    // 합집합 구하기 (jedis.sunion)
    // union: EVENT1과 EVENT2의 모든 멤버를 합쳐 Set으로 반환합니다.
    Set<String> allUsers = redisTemplate.opsForSet().union(EVENT1_KEY, EVENT2_KEY);
    log.info("합집합 (All Users): {}", allUsers); // {"User1", "User2", "User3", "User4"}
    
    // 차집합 구하기 (EVENT1에는 있지만 EVENT2에는 없는 사용자)
    // difference: 첫 번째 키(EVENT1)에는 있지만 나머지 키(EVENT2)에는 없는 멤버를 반환합니다.
    Set<String> onlyInEvent1 = redisTemplate.opsForSet().difference(EVENT1_KEY, EVENT2_KEY);
    log.info("차집합 (Only in Event1): {}", onlyInEvent1); // {"User1"}
    ```

**활용 사례:**

- 이벤트에 참여한 고유 사용자 목록을 저장하여 중복 참여를 방지합니다.
- 블로그 게시물에 부여된 태그들을 관리하고, 특정 태그를 가진 모든 게시물을 찾을 때.
- 두 그룹의 사용자 중 공통으로 관심사를 가진 사용자를 찾거나 (교집합), 특정 상품을 구매한 고객 중 다른 상품도 구매한 고객을 분석할 때 (합집합/차집합).

### Hash (해시)

**특징:**

- 하나의 `Key` 아래에 여러 개의 **필드-값(Field-Value) 쌍**을 저장하는 데이터 구조예요. 관계형 데이터베이스의 레코드(행)나 자바스크립트 객체와 유사해요.
- 각 필드는 문자열이고, 그 필드에 해당하는 값도 문자열이에요.
- 필드 단위로 데이터를 읽거나 쓸 수 있어 **데이터 저장 공간을 효율적으로 사용**하고, 특정 객체의 속성만 빠르게 조회하거나 업데이트할 때 유용해요.

**주요 용도:**

- **객체나 레코드 저장**: 사용자 프로필, 상품 정보, 설정 값 등 여러 속성을 가진 단일 객체를 저장할 때 사용해요.
- **사용자 속성 관리**: 사용자의 이름, 이메일, 나이, 마지막 로그인 시간 등 다양한 속성들을 한 번에 관리할 수 있어요.

**예제:**

- **사용자 프로필 저장:**

    ```java
    // hSet: Hash에 특정 필드(Field)와 값(Value)을 저장합니다.
    redisTemplate.opsForHash().put(USER_PROFILE_KEY, "name", "John Doe");
    redisTemplate.opsForHash().put(USER_PROFILE_KEY, "email", "john.doe@example.com");
    redisTemplate.opsForHash().put(USER_PROFILE_KEY, "age", "30");
    redisTemplate.opsForHash().put(USER_PROFILE_KEY, "city", "Seoul");
    ```

- **필드 단위 조회:**

    ```java
    // get: Hash Key에서 특정 필드에 해당하는 값을 조회합니다.
    String name = (String) redisTemplate.opsForHash().get(USER_PROFILE_KEY, "name");
    String email = (String) redisTemplate.opsForHash().get(USER_PROFILE_KEY, "email");
    
    log.info("조회된 이름 (name): {}", name);     // John Doe
    log.info("조회된 이메일 (email): {}", email); // john.doe@example.com
    ```

- **모든 필드-값 쌍 조회:**

    ```java
    // entries: Hash Key의 모든 필드-값 쌍을 Map<Object, Object> 형태로 반환합니다.
    Map<Object, Object> userProfile = redisTemplate.opsForHash().entries(USER_PROFILE_KEY);
    
    log.info("{}: 모든 필드-값 쌍 조회: {}", USER_PROFILE_KEY, userProfile);
    // 출력: {name=John Doe, email=john.doe@example.com, age=30, city=Seoul}
    ```

**활용 사례:**

- 사용자 정보(이름, 이메일, 나이, 성별 등)를 하나의 키 아래 효율적으로 관리하여, 사용자 ID만 알면 모든 속성을 빠르게 가져올 수 있습니다.
- 상품의 속성 데이터(상품명, 가격, 재고, 설명 등)를 저장하고 관리할 때.
- 게시글의 메타데이터(작성자, 작성일, 조회수 등)를 효율적으로 저장할 때.

### Sorted Set (정렬된 집합)

**특징:**

- **값(Value)과 함께 숫자 형태의 점수(Score)를 저장**하는 데이터 구조예요.
- 저장된 요소들은 이 **점수를 기준으로 항상 오름차순 또는 내림차순으로 자동 정렬**돼요.
- **중복된 값은 허용하지 않지만, 중복된 점수는 허용**해요. (점수가 같으면 값이 사전식으로 정렬)
- 특정 **점수 범위나 순위 범위에 해당하는 데이터를 효율적으로 조회**할 수 있어요.

**주요 용도:**

- **순위 관리 (리더보드)**: 게임 점수, 사용자 랭킹, 인기 게시글 순위 등 점수를 기반으로 순위를 매겨야 하는 시스템에 가장 이상적이에요.
- **시간 기준 정렬 데이터 관리**: 이벤트 발생 시간, 메시지 전송 시간 등을 점수로 사용하여 시간 순서대로 데이터를 정렬하고 조회할 때 활용돼요.

**예제:**

- **게임 순위 저장 (점수와 함께 저장):**

    ```java
    // add: 값(member)과 점수(score)를 함께 저장합니다.
    redisTemplate.opsForZSet().add(LEADERBOARD_KEY, "Player1", 1500.0);
    redisTemplate.opsForZSet().add(LEADERBOARD_KEY, "Player2", 2000.0);
    redisTemplate.opsForZSet().add(LEADERBOARD_KEY, "Player3", 1800.0);
    ```

- **상위 순위 조회 (내림차순으로 상위 2명 조회):**

    ```java
    // reverseRange: 점수가 높은 순(내림차순)으로 지정된 범위(0번째부터 1번째까지, 즉 상위 2명)의 멤버를 조회합니다.
    Set<String> topPlayers = redisTemplate.opsForZSet().reverseRange(LEADERBOARD_KEY, 0, 1);
    log.info("상위 2명 조회 (내림차순): {}", topPlayers);
    // 결과: [Player2, Player3] (Redis의 순서대로 출력되며, Set이 아닌 List와 유사한 순서로 반환됨)
    ```

- **점수 업데이트:**

    ```java
    // incrementScore: 특정 멤버의 점수를 지정된 값만큼 증가시킵니다.
    Double newScore = redisTemplate.opsForZSet().incrementScore(LEADERBOARD_KEY, "Player1", 100.0);
    log.info("Player1의 점수 업데이트: 1500.0 -> {}", newScore); // 1600.0
    ```

- **특정 점수 범위 조회:**

    ```java
    // rangeByScore: 지정된 점수 범위 내의 멤버를 조회합니다.
    Set<String> playersInRange = redisTemplate.opsForZSet().rangeByScore(LEADERBOARD_KEY, 1600.0, 1900.0);
    log.info("점수 1600.0 ~ 1900.0 범위 플레이어: {}", playersInRange);
    // 결과: [Player1, Player3]
    ```

- **멤버의 현재 순위 조회 (0부터 시작):**

    ```jsx
    // rank: 점수가 낮은 순(오름차순)으로 해당 멤버의 순위를 반환합니다.
    Long rankOfPlayer3 = redisTemplate.opsForZSet().rank(LEADERBOARD_KEY, "Player3");
    log.info("Player3의 오름차순 순위 (0부터 시작): {}", rankOfPlayer3); 
    // 1 (0:Player1, 1:Player3, 2:Player2)
    ```

**활용 사례:**

- 실시간으로 변동하는 점수를 기반으로 리더보드를 구축할 때.
- 커뮤니티 사이트에서 게시글의 '추천수'나 '조회수'를 기준으로 인기 게시글 순위를 관리할 때.
- 타임라인 피드처럼 시간 순서대로 정렬되어야 하는 데이터를 저장하고, 특정 시간 범위의 데이터를 효율적으로 가져올 때.

### Redis 데이터 타입 요약 비교

| 데이터 타입         | 주요 특징                         | 활용 사례                                     |
|----------------|-------------------------------|-------------------------------------------|
| **String**     | 단순한 Key-Value 저장, 숫자 증가/감소 가능 | 사용자 세션 관리, 웹 페이지 조회수 카운터, 캐싱              |
| **List**       | 순서를 유지하는 값의 목록, 양방향 입출력 가능    | 작업 대기열 (Queue/Stack), 채팅 메시지 기록, 최근 활동 내역 |
| **Set**        | 중복을 허용하지 않는 값의 집합, 집합 연산 지원   | 고유 사용자 목록, 태그 관리, 친구 목록, 투표 참여자           |
| **Hash**       | 하나의 Key 아래 여러 필드-값 쌍으로 저장     | 사용자 프로필 정보, 상품 속성, 객체 데이터 저장              |
| **Sorted Set** | 값과 점수를 저장하며 점수를 기준으로 자동 정렬    | 게임 리더보드, 실시간 랭킹, 시간 기반 데이터 정렬             |

Redis의 다양한 데이터 타입은 각각의 용도에 맞게 최적화되어 있어요. 여러분의 서비스가 필요로 하는 데이터의 형태와 접근 방식을 고려하여 적절한 데이터 타입을 선택한다면, Redis의 강력한 성능과 효율성을
최대한으로 끌어올릴 수 있을 거예요.