# 3일차. Redis 캐싱 전략 실습

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 캐싱(Caching)의 기본 원리를 이해하고, 시스템 성능을 극대화하는 다양한 캐싱 전략을 심층적으로 다룹니다. 특히, Cache-Aside, Write-through, Write-back, Write-around와 같은 주요 전략들의 작동 방식, 장단점, 그리고 서비스 적용 사례를 집중적으로 학습합니다. 

나아가, 실제 애플리케이션 환경에서 Redis를 활용하여 데이터베이스의 쿼리 최적화와 사용자 세션 관리 등 핵심 기능에 캐싱을 적용하는 실질적인 방법과 성능 최적화 기술을 익혀, 안정적이면서도 고성능을 발휘하는
시스템을 설계 방법을 익힙니다.

</aside>

## **캐싱의 기본 개념**

### **캐싱이란?**

- **캐싱**은 자주 접근하는 데이터를 **임시 저장소**(메모리나 디스크)에 저장하여, 동일한 데이터 요청 시 **더 빠르게 제공**하는 기술입니다.
- 캐싱은 속도와 성능을 향상시키기 위해 자주 사용하는 데이터의 중복 작업을 줄입니다.
- 저장소 유형:
    - **인메모리 저장소**: RAM에 데이터를 저장하여 빠르게 접근.
    - **디스크 기반 저장소**: SSD/HDD에 캐싱 데이터를 저장(일반적으로 속도는 RAM보다 느림).

### **캐싱의 필요성과 장점**

**1. 속도 향상**

- 캐싱은 데이터베이스 쿼리나 API 호출보다 **몇 배 빠른 데이터 액세스**를 제공합니다.
- 데이터베이스로 직접 요청하지 않고 캐시에서 데이터 반환.

**사례:**

- **검색 기능**:
    - 사용자가 검색한 결과를 캐싱하여 동일한 검색어에 대해 즉시 응답.
- **예시**:
    - 요청 1: 데이터베이스에서 검색 결과를 가져와 캐싱.
    - 요청 2: 동일한 검색어 요청 시 캐시에서 결과를 반환.

```java
String cachedResult = redisTemplate.opsForValue().get("search:query");

if(cachedResult ==null){
cachedResult =database.

search("query");
    redisTemplate.

opsForValue().

set("search:query",cachedResult, Duration.ofMinutes(10));
        }

        return cachedResult;
```

**2. 부하 감소**

- 캐싱은 데이터베이스나 API 서버의 **부하를 줄이고 안정성**을 높입니다.
- 빈번한 데이터 요청을 캐싱하여 시스템 성능을 최적화.

**사례:**

- **대규모 트래픽 처리**:
    - 인기 있는 블로그 게시글을 캐싱하여, 데이터베이스 부하 없이 수백만 요청 처리.
- **예시**:
    - 블로그 게시글 데이터:
        - **캐싱 전**: 1000명의 사용자가 데이터베이스 요청 → 부하 증가.
        - **캐싱 후**: 1000명의 사용자가 캐시에서 데이터 반환 → 부하 감소.

```java

@PostMapping("/blog/{id}")
public BlogPost getBlogPost(@PathVariable String id) {
    String cacheKey = "blog:post:" + id;
    BlogPost blogPost = redisTemplate.opsForValue().get(cacheKey);

    if (blogPost == null) {
        blogPost = blogPostRepository.findById(id);
        redisTemplate.opsForValue().set(cacheKey, blogPost, Duration.ofMinutes(30));
    }

    return blogPost;
}
```

**3. 비용 절감**

- 캐싱은 **데이터베이스 호출 비용을 절감**하고, 시스템 확장을 줄여 비용 효율성을 높입니다.

**사례:**

- **외부 API 호출 비용 감소**:
    - 외부 서비스의 가격 데이터(API 호출)를 캐싱하여 중복 호출을 줄이고 비용 절감.
- **예시**:
    - 환율 데이터 캐싱:
        - API 호출은 1회만 수행하고, 결과를 캐시하여 24시간 동안 재사용.

```java
String exchangeRate = redisTemplate.opsForValue().get("exchangeRate:USD_EUR");

if(exchangeRate ==null){
exchangeRate =externalApi.

getExchangeRate("USD","EUR");
    redisTemplate.

opsForValue().

set("exchangeRate:USD_EUR",exchangeRate, Duration.ofHours(24));
        }

        return exchangeRate;
```

### **캐싱의 단점과 고려사항**

1. **데이터 일관성 문제**:
    - 데이터 소스가 변경되었을 때 캐시와의 불일치 발생.
    - **해결**: 캐시 만료 정책(TTL) 설정.
2. **메모리 용량 문제**:
    - 인메모리 저장소는 RAM을 사용하므로 용량이 제한됨.
    - **해결**: **LRU(Least Recently Used)** 또는 **LFU(Least Frequently Used)** 정책 적용.
3. **캐시 무효화**:
    - 중요한 데이터 변경 시 캐시를 무효화하여 최신 데이터를 유지.
    - **해결**: 데이터 업데이트 시 캐시 제거.

```java
redisTemplate.delete("search:query");
```

---

## 캐싱 전략의 종류

**캐싱 전략**은 데이터를 캐시에 어떻게 저장하고 조회하며, 원본 데이터(보통 데이터베이스)와의 일관성을 어떻게 유지할지 정의하는 다양한 접근 방식을 의미해요. 각각의 전략은 특정 시스템의 **읽기/쓰기 빈도,
데이터 일관성 요구 사항, 그리고 복잡성** 등의 요소를 고려하여 최적의 성능과 안정성을 제공하도록 설계되었죠. 이 전략들을 이해하면 여러분의 서비스에 가장 적합한 캐싱 방식을 선택할 수 있습니다.

### Cache-aside (캐시-어사이드) 패턴

- **Cache-aside (캐시-어사이드)**는 가장 널리 사용되고 직관적인 캐싱 패턴이에요. 애플리케이션 코드가 캐시와 데이터베이스 사이에서 데이터를 직접 관리하는 방식이죠.

**작동 방식:**

1. **데이터 조회 요청**: 애플리케이션은 데이터를 조회할 때 **가장 먼저 캐시(예: Redis, Memcached)에 해당 데이터가 있는지 확인**해요.
2. **캐시 히트 (Cache Hit)**: 만약 캐시에 데이터가 있다면(즉, `cachedData != null`), 애플리케이션은 **캐시에서 데이터를 즉시 가져와 사용자에게 반환**합니다. 이 경우
   데이터베이스까지 갈 필요가 없어 매우 빠르죠.
3. **캐시 미스 (Cache Miss)**: 캐시에 데이터가 없다면(`cachedData == null`), 애플리케이션은 **원본 데이터 소스(예: 데이터베이스)에 직접 접근하여 데이터를 조회**해요.
4. **데이터 캐싱**: 데이터베이스에서 데이터를 성공적으로 가져왔다면, 애플리케이션은 그 데이터를 **사용자에게 반환하는 동시에 다음 요청을 위해 캐시에도 저장**합니다. 이때, 데이터가 캐시에 얼마나 오래
   머무를지 **TTL(Time-To-Live)**을 설정할 수 있어요.

```java

@SpringBootTest
public class CachePatternTest {

    private static final Logger log = LoggerFactory.getLogger(CachePatternTest.class);

    private Map<Long, String> cacheTemplate = new HashMap<>();
    private Map<Long, String> userRepository = new HashMap<>();

    @BeforeEach
    void setUp() {
        userRepository.put(1L, "김철수");
        userRepository.put(2L, "최민수");
    }

    @Test
    public void cacheAsidePattern() {
        Long searchUserId = 1L;

        String cachedData = cacheTemplate.get(searchUserId);

        if (cachedData != null) {
            log.info("캐시에서 온 데이터 : {}", cachedData);
            return;
        }

        log.info("사용자 ID {}의 데이터를 데이터베이스에서 조회합니다.", searchUserId);

        String dbData = userRepository.get(searchUserId);

        if (StringUtils.hasText(dbData)) {
            cacheTemplate.put(searchUserId, dbData);
            log.info("사용자 ID {}의 데이터를 캐시에 저장했습니다.", searchUserId);
        } else {
            log.info("사용자 ID {}의 데이터가 데이터베이스에 존재하지 않습니다.", searchUserId);
        }
    }
}
```

**장점:**

- **읽기 성능 최적화**: 자주 조회되는 데이터가 캐시에 저장되면, 이후 요청부터는 데이터베이스 접근 없이 캐시에서 빠르게 데이터를 가져올 수 있어 읽기 성능이 비약적으로 향상돼요.
- **캐시 공간 효율성**: 오직 애플리케이션이 요청하고 필요로 하는 데이터만 캐시에 저장되기 때문에 불필요한 데이터를 캐싱하지 않아 캐시 메모리를 효율적으로 사용할 수 있어요.
- **유연성**: 캐시 미스 시 데이터베이스에서 데이터를 가져오는 방식이므로, 캐시 서버에 장애가 발생하더라도 최소한의 기능(데이터베이스 접근)은 유지할 수 있어요.

**단점:**

- **캐시 미스 시 초기 응답 지연**: 캐시에 데이터가 없는 첫 조회 요청(캐시 미스)이 발생하면, 데이터베이스까지 접근하여 데이터를 가져와야 하므로 일반적인 데이터베이스 조회와 비슷한 시간이 소요되어 응답
  시간이 길어질 수 있어요.
- **데이터 일관성 문제**: 원본 데이터베이스의 데이터가 변경되었을 때, 캐시에 저장된 데이터는 여전히 오래된(Stale) 데이터를 가지고 있을 수 있어요. 이를 **데이터 불일치**라고 하죠. 이를 해결하기
  위해 TTL 설정이나 캐시 무효화 전략이 필요해요.

**사용 사례:**

- **읽기 요청이 쓰기 요청보다 압도적으로 많은 시스템**: 뉴스 기사, 블로그 게시글, 사용자 프로필 정보, 상품 상세 페이지 등 자주 조회되지만 변경은 infrequent한 데이터에 아주 효과적이에요.
- **자주 변경되지 않는 참조성 데이터**: 예를 들어, 특정 설정 값, 지역 코드 목록, 인기 상품 목록 등 데이터 변경 주기가 긴 경우에 적합해요.

### Write-through (라이트-스루) 패턴

- **Write-through (라이트-스루)**는 데이터를 변경할 때 **캐시와 원본 데이터 소스(데이터베이스)에 동시에 데이터를 기록하는 패턴**이에요. 캐시와 데이터베이스 간의 **강력한 데이터 일관성**을
  보장하는 데 중점을 둡니다.

**작동 방식:**

1. **데이터 변경 요청**: 애플리케이션이 데이터를 변경해야 할 때, **먼저 캐시에 데이터를 쓴 다음, 이어서 원본 데이터베이스에도 동일한 데이터를 씁니다.**
2. **동기화된 쓰기**: 캐시와 데이터베이스 **양쪽 모두에 쓰기 작업이 성공적으로 완료되어야만 전체 쓰기 작업이 성공한 것으로 간주**돼요. 마치 하나의 트랜잭션처럼 동작하죠.
3. **캐시 업데이트**: 캐시는 항상 최신 데이터를 유지하게 됩니다.

```java

@Test
public void writeThroughPattern() {
    Long updateUserId = 1L;
    String updateData = "김수현";

    log.info("Write-through: 사용자 ID {}의 데이터 저장 요청.", updateUserId);

    try {
        cacheTemplate.put(updateUserId, updateData);
        log.info("캐시에 사용자 ID {}의 데이터 저장 완료.", updateUserId);

        userRepository.put(updateUserId, updateData);
        log.info("데이터베이스에 사용자 ID {}의 데이터 저장 완료.", updateUserId);

        log.info("Write-through: 사용자 ID {}의 데이터 캐시와 DB에 성공적으로 저장되었습니다.", updateUserId);
    } catch (Exception e) {
        log.info("Write-through 실패! 사용자 ID {} 의 데이터 저장 중 오류 발생: {}", updateUserId, e.getMessage());
        throw new RuntimeException("데이터 저장 실패", e);
    }
}
```

**장점:**

- **높은 데이터 일관성**: 데이터가 캐시와 데이터베이스에 항상 동시에 기록되므로, **캐시에 저장된 데이터가 항상 최신 상태임을 보장**할 수 있어요. 읽기 요청 시 캐시에서 바로 최신 데이터를 가져올 수
  있다는 확신을 줘요.
- **쓰기 후 바로 읽기 가능**: 데이터를 쓴 직후 바로 읽으려고 할 때, 캐시에는 이미 최신 데이터가 있기 때문에 캐시 히트율이 높고 빠른 응답을 기대할 수 있어요.

**단점:**

- **쓰기 성능 저하**: 데이터를 변경할 때마다 캐시와 데이터베이스 **두 곳에 동시에 쓰기 작업을 해야 하므로, 쓰기 요청이 많은 시스템에서는 전반적인 쓰기 성능이 느려질 수** 있어요. 네트워크 지연이나
  데이터베이스 쓰기 부하가 직접적으로 영향을 미치게 됩니다.
- **복구 복잡성**: 만약 캐시나 데이터베이스 중 한 곳에 쓰기 실패가 발생하면, 두 시스템 간의 데이터 일관성을 유지하기 위한 롤백 또는 재시도 로직이 필요할 수 있어요.

**사용 사례:**

- **데이터 일관성이 매우 중요한 시스템**: 금융 거래 기록, 재고 관리, 사용자 권한 변경, 주문 처리 등 **단 1비트의 데이터 불일치도 허용되지 않는 경우**에 적합해요.
- **읽기와 쓰기 요청이 비교적 균형을 이루는 시스템**: 쓰기 빈도가 아주 높지 않으면서도, 읽기 시 항상 최신 데이터가 필요한 경우에 유용해요.

### Write-back (라이트-백) 패턴

- **Write-back (라이트-백)**은 데이터를 변경할 때 **일단 캐시에만 빠르게 데이터를 저장하고, 원본 데이터 소스(데이터베이스)는 나중에 비동기적으로 업데이트하는 패턴**이에요. **쓰기 성능을 극대화
  **하는 데 초점을 맞춥니다.

**작동 방식:**

1. **데이터 변경 요청**: 애플리케이션이 데이터를 변경하면, **오직 캐시에만 해당 데이터를 기록하고 바로 사용자에게 "쓰기 완료" 응답**을 보냅니다.
2. **비동기 업데이트**: 캐시에 저장된 변경된 데이터는 **정해진 주기(예: 5분마다), 특정 임계치 도달 시, 또는 시스템 부하가 적을 때 등 정해진 정책에 따라 비동기적으로(백그라운드에서) 데이터베이스에
   일괄적으로 기록**돼요. 이 과정에서 여러 개의 쓰기 요청이 하나로 묶여(Batching) 데이터베이스에 전달될 수도 있어요.
3. **데이터베이스 지연 동기화**: 데이터베이스는 캐시보다 뒤늦게 업데이트되기 때문에, 일시적으로 캐시와 데이터베이스 간에 데이터 불일치가 발생할 수 있어요.

```java

@Test
public void writeBackPattern() {
    Long updateUserId = 1L;
    String updateData = "김수현";

    log.info("Write-back: 사용자 ID {}의 데이터 저장 요청 (캐시 우선).", updateUserId);

    cacheTemplate.put(updateUserId, updateData);
    log.info("캐시에 사용자 ID {}의 데이터 저장 완료. (응답 즉시 반환)", updateUserId);

    // 실제 프로덕션에서는 메시지 큐(Kafka, RabbitMQ)나 스케줄러(Quartz)와 결합하여 견고하게 구현됨
    CompletableFuture.runAsync(() -> {
        try {
            userRepository.put(updateUserId, updateData);
            log.info("비동기 DB 업데이트 완료: 사용자 ID {}의 데이터가 DB에 최종 저장되었습니다.", updateUserId);
        } catch (Exception e) {
            log.info("비동기 DB 업데이트 실패! 사용자 ID {} : {}", updateUserId, e.getMessage());
        }
    });
}
```

**장점:**

- **최고의 쓰기 성능**: 데이터를 캐시에만 쓰면 되므로, **쓰기 작업이 엄청나게 빠릅니다.** 데이터베이스의 응답을 기다릴 필요가 없기 때문이죠. 쓰기 요청이 폭증하는 시스템에서 병목 현상을 크게 줄일 수
  있어요.
- **네트워크/DB 부하 감소**: 데이터베이스로의 쓰기 요청을 모아서 처리(배치 처리)하거나, 부하가 적은 시간에 처리할 수 있어 네트워크 트래픽과 데이터베이스 부하를 줄일 수 있어요.

**단점:**

- **데이터 손실 위험**: 데이터베이스에 아직 기록되지 않고 캐시에만 존재하는 데이터가 있는 동안, **캐시 서버에 장애가 발생하면 해당 데이터가 영구적으로 손실될 수** 있어요. 이는 Write-back 패턴의
  가장 큰 위험 요소입니다.
- **데이터 일관성 문제**: 캐시에는 최신 데이터가 있지만, 데이터베이스에는 아직 반영되지 않은 데이터가 있을 수 있어요. 다른 시스템이 데이터베이스에서 데이터를 조회할 경우 오래된 데이터를 가져갈 수 있습니다.
- **복구 복잡성**: 캐시 서버가 다운되거나 재시작될 때, 캐시에만 저장된 변경사항들을 어떻게 안전하게 데이터베이스에 반영할지 복구 로직이 복잡해질 수 있어요.

**사용 사례:**

- **쓰기 빈도가 매우 높고 실시간으로 데이터 손실이 조금 발생해도 무방한 시스템**: 실시간 로그 수집, 게임 플레이 중인 사용자 세션 데이터, 임시 분석 데이터, 좋아요/싫어요 카운트 등 **일관성보다 쓰기
  성능이 훨씬 더 중요한 경우**에 주로 사용돼요.
- **대규모 배치 처리**: 짧은 시간에 많은 데이터를 일괄적으로 처리해야 할 때 효율적이에요.

### Write-around (라이트-어라운드) 패턴

- **Write-around (라이트-어라운드)**는 데이터를 변경할 때 **캐시를 완전히 우회하여 오직 원본 데이터 소스(데이터베이스)에만 데이터를 저장하는 패턴**이에요. 캐시는 오로지 읽기 성능 향상에만
  기여하고 쓰기 작업에는 관여하지 않습니다.

**작동 방식:**

1. **데이터 변경 요청**: 애플리케이션이 데이터를 변경할 때, **캐시는 전혀 건드리지 않고 바로 데이터베이스에만 데이터를 저장**해요. 캐시에는 이 새로운 데이터가 반영되지 않아요.
2. **읽기 요청 시 캐시 업데이트**: 이후 해당 데이터에 대한 **읽기 요청이 들어와서 캐시에 데이터가 없다면 (캐시 미스)**, 그때서야 데이터베이스에서 최신 데이터를 가져와 캐시에 저장합니다.
3. **캐시 무효화 (선택적)**: 만약 기존에 캐시에 이 데이터의 오래된 버전이 있었다면, 쓰기 작업 시 캐시에서 해당 데이터를 명시적으로 삭제(invalidate)하여 다음 읽기 요청 시 데이터베이스에서 최신
   데이터를 가져오도록 강제할 수 있어요.

```java

@Test
public void writeAroundPattern() {
    Long updateUserId = 1L;
    String updateData = "김수현";

    log.info("Write-around: 사용자 ID {}의 데이터 저장 요청 (DB에만 저장).", updateUserId);

    userRepository.put(updateUserId, updateData);
    log.info("데이터베이스에 사용자 ID {}의 데이터 저장 완료.", updateUserId);

    //선택 사항: 만약 캐시에 해당 userId의 오래된 데이터가 있을 수 있다면, 명시적으로 삭제하여 다음 읽기 시 DB에서 가져오도록 유도.
    cacheTemplate.remove(updateUserId);
    log.info("(선택적) 사용자 ID {}의 캐시 데이터 삭제 완료.", updateUserId);
    //이후, cacheAsidePattern()과 동일한 로직으로 조회 시, 캐시 갱신
}
```

**장점:**

- **쓰기 성능에 캐시 영향 없음**: 쓰기 작업이 캐시를 거치지 않으므로, **캐시의 성능이나 부하가 쓰기 작업에 전혀 영향을 주지 않아요.** 데이터베이스의 쓰기 성능이 곧 전체 쓰기 성능이 됩니다.
- **데이터베이스 최신 데이터 보장**: 항상 데이터베이스에 저장된 데이터가 최신임을 신뢰할 수 있어요.

**단점:**

- **쓰기 후 읽기 시 초기 응답 지연**: 데이터를 쓴 직후 바로 읽으려고 하면, 캐시에는 해당 데이터가 없거나 오래된 데이터일 수 있으므로 **반드시 데이터베이스까지 접근해야 해요 (캐시 미스 발생).** 이로
  인해 초기 응답 시간이 길어질 수 있어요.
- **캐시 히트율 저하 가능성**: 쓰기 작업이 잦고 읽기 요청이 비교적 적은 데이터의 경우, 캐시에 저장될 기회가 적어 캐시 히트율이 낮아질 수 있어요.

**사용 사례:**

- **쓰기 요청은 많지만, 해당 데이터를 즉시 읽어올 필요는 적은 시스템**: 예를 들어, 실시간으로 발생하는 대량의 로그 데이터 수집, 분석용으로만 사용되는 임시 데이터 기록 등 쓰기 빈도가 매우 높고 읽기는
  나중에 배치 처리되는 유형에 적합해요.
- **캐시를 오직 읽기 성능 향상에만 사용하려는 경우**: 캐시의 복잡성을 최소화하고 싶을 때 고려해 볼 수 있어요.

### 캐싱 전략 요약 비교

각 캐싱 전략은 고유한 특징과 장단점을 가지므로, 여러분의 시스템이 무엇을 우선시하는지에 따라 현명하게 선택해야 합니다.

| 패턴                | 특징                              | 주요 장점                         | 주요 단점                            | 적합한 시나리오                          |
|-------------------|---------------------------------|-------------------------------|----------------------------------|-----------------------------------|
| **Cache-aside**   | 앱이 캐시를 먼저 확인, 없으면 DB 접근 후 캐싱    | 높은 읽기 성능, 효율적 캐시 공간 사용        | 캐시 미스 시 초기 지연, 데이터 불일치 가능성       | 읽기 요청이 많은 시스템 (뉴스, 블로그, 프로필)      |
| **Write-through** | 데이터 변경 시 캐시와 DB에 동시에 저장         | 높은 데이터 일관성, 쓰기 후 즉시 읽기 가능     | 쓰기 성능 저하 (두 번의 쓰기 작업), 복구 복잡성    | 데이터 일관성(정합성)이 매우 중요한 시스템 (금융, 재고) |
| **Write-back**    | 캐시에만 저장 후 DB는 나중에 비동기 업데이트      | 최고의 쓰기 성능, DB 부하 감소           | **데이터 손실 위험 (캐시 장애 시)**, 일시적 불일치 | 쓰기 빈도가 매우 높은 시스템 (로그, 세션, 임시 데이터) |
| **Write-around**  | 데이터 변경 시 DB에만 저장, 캐시는 읽기 시 업데이트 | 쓰기 성능에 캐시 영향 없음, DB 최신 데이터 보장 | 쓰기 후 읽기 시 초기 지연, 캐시 히트율 낮을 수 있음  | 쓰기 많고 읽기는 적거나 나중에 배치 처리되는 시스템     |

이러한 캐싱 전략들을 이해하고 조합하여 사용하면, 여러분의 서비스가 더 빠르고 안정적으로 작동할 수 있을 거예요. 어떤 전략이 가장 적합할지 더 자세히 논의해보고 싶으신가요?

---

## Redis를 활용한 캐싱 전략

Redis는 애플리케이션의 성능을 혁신적으로 개선할 수 있는 강력한 캐싱 도구예요. 데이터의 읽기와 쓰기 빈도, 그리고 데이터 일관성에 대한 요구사항에 따라 다양한 캐싱 전략을 선택하여 구현할 수 있습니다. 여기서는
대표적인 캐싱 전략들을 실제 코드 예제와 함께 자세히 살펴볼게요.

### Cache-aside (캐시-어사이드) 패턴 구현

**설명:**

**Cache-aside (캐시-어사이드)** 패턴은 가장 널리 사용되는 캐싱 전략이에요. 애플리케이션이 직접 캐시를 관리하는 방식으로, 데이터 요청이 들어오면 **먼저 캐시를 확인하고, 캐시에 데이터가 없을 때만
원본 데이터 소스(데이터베이스 등)에서 데이터를 가져온 후 캐시에 저장**하는 방식입니다.

- **데이터 조회 흐름:**
    1. 클라이언트가 데이터를 요청하면, 애플리케이션은 **먼저 Redis 캐시에서 해당 데이터를 조회**합니다.
    2. **캐시 히트 (Cache hit)**: 캐시에 데이터가 존재하면, 즉시 캐시에서 데이터를 반환하여 매우 빠른 응답 속도를 제공합니다.
    3. **캐시 미스 (Cache miss)**: 캐시에 데이터가 없으면, 애플리케이션은 **데이터베이스와 같은 원본 데이터 소스에서 데이터를 조회**합니다.
    4. 데이터베이스에서 데이터를 성공적으로 가져왔다면, 애플리케이션은 이 데이터를 **사용자에게 반환하는 동시에 Redis 캐시에도 저장**하여 다음 요청 시 빠르게 응답할 수 있도록 준비합니다.

**장점:**

- **읽기 성능 최적화**: 자주 접근하는 데이터가 캐시에 저장되므로, 데이터베이스로의 직접적인 접근을 줄여 읽기 작업의 응답 속도를 비약적으로 향상시킵니다.
- **데이터베이스 부하 감소**: 반복적인 데이터 조회 요청이 캐시에서 처리되므로, 데이터베이스의 부하를 크게 줄여 시스템 전반의 안정성을 높입니다.
- **낮은 결합도**: 캐시 서버에 문제가 발생하더라도, 애플리케이션은 데이터베이스를 통해 데이터를 조회할 수 있으므로 서비스가 완전히 중단되는 것을 방지할 수 있습니다 (Graceful Degradation).

**단점:**

- **Cache miss 발생 시 초기 응답 시간 지연**: 캐시에 데이터가 없는 첫 요청(Cache miss)의 경우, 데이터베이스까지 접근해야 하므로 일반적인 데이터베이스 조회와 동일한 시간이 소요되어 응답
  시간이 길어질 수 있습니다.
- **쓰기 작업 시 데이터 일관성 관리**: 데이터베이스에서 데이터가 변경되었을 때, 캐시에 있는 오래된(Stale) 데이터를 어떻게 최신으로 유지할지 별도의 **캐시 무효화(Cache Invalidation)**
  전략이 필요합니다. 이를 제대로 관리하지 않으면 데이터 불일치 문제가 발생할 수 있습니다.

**코드 예제 (Java - Spring Boot 환경 가정):**

아래 예제는 `RedisService`를 활용하여 `CategoryResponse` 구조를 캐싱하는 시나리오를 보여줍니다.

```java

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    //TODO: Constants 클래스로 통합 필요
    private static final String CACHE_KEY_CATEGORY = "cachedCategories";

    private final RedisTemplate<String, String> redisTemplate;

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAllForCacheAside() {
        // 1. 캐시에서 카테고리 구조 데이터 조회 시도
        String cachedCategories = redisTemplate.opsForValue().get(CACHE_KEY_CATEGORY);

        // 2. 캐시 히트
        if (!ObjectUtils.isEmpty(cachedCategories)) {
            log.info("Cache Hit: categoryStruct for key = {}", CACHE_KEY_CATEGORY);
            return JsonUtil.fromJsonList(cachedCategories, CategoryResponse.class);
        }

        // 3. 캐시 미스, 데이터베이스에서 조회 (findAll() 호출)
        log.info("Cache Miss: categoryStruct for key = {}", CACHE_KEY_CATEGORY);
        List<CategoryResponse> categories = findAll();

        // 4. 데이터베이스에서 조회한 데이터를 캐시에 저장
        if (!categories.isEmpty()) {
            String cacheCategories = JsonUtil.toJson(categories);
            redisTemplate.opsForValue().set(CACHE_KEY_CATEGORY, cacheCategories);
        }

        return categories;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        List<Category> categories = categoryRepository.findAll();

        Map<Long, CategoryResponse> categoryResponseMap = new HashMap<>();

        for (Category category : categories) {
            CategoryResponse response = CategoryResponse.builder()
                    .id(category.getId())
                    .name(category.getName())
                    .childCategories(new ArrayList<>())
                    .build();
            categoryResponseMap.put(category.getId(), response);
        }

        List<CategoryResponse> rootCategories = new ArrayList<>();
        for (Category category : categories) {
            CategoryResponse categoryResponse = categoryResponseMap.get(category.getId());

            if (ObjectUtils.isEmpty(category.getParentCategory())) {
                rootCategories.add(categoryResponse);

            } else {
                CategoryResponse parentResponse
                        = categoryResponseMap.get(category.getParentCategory().getId());

                if (parentResponse != null) {
                    parentResponse.getChildCategories().add(categoryResponse);
                }
            }
        }

        return rootCategories;
    }
}
```

### Write-through (라이트-스루) 와 Write-back (라이트-백) 전략

데이터 쓰기 작업 시 캐시와 원본 데이터 소스(데이터베이스)를 어떻게 동기화할지에 따라 Write-through와 Write-back 전략으로 나눌 수 있어요.

**Write-through (라이트-스루)**

**설명:**

**Write-through (라이트-스루)** 패턴은 **데이터 쓰기 요청이 발생했을 때, 캐시와 원본 데이터 소스(데이터베이스)에 동시에 데이터를 업데이트**하는 전략이에요. 캐시와 데이터베이스 모두에 쓰기
작업이 성공적으로 완료되어야만 클라이언트에게 쓰기 성공 응답을 보냅니다.

- **데이터 쓰기 흐름:**
    1. 클라이언트가 데이터 변경을 요청하면, 애플리케이션은 **캐시에 데이터를 기록함과 동시에 데이터베이스에도 동일한 데이터를 기록**합니다.
    2. 두 쓰기 작업이 모두 성공적으로 완료될 때까지 기다렸다가, 클라이언트에게 응답을 반환합니다.
    3. 이로 인해 **캐시는 항상 최신 데이터를 유지**하게 됩니다.

**장점:**

- **강력한 데이터 일관성 보장**: 캐시와 데이터베이스의 데이터가 항상 동기화되므로, 캐시에 저장된 데이터가 항상 최신 상태임을 확신할 수 있습니다. 데이터 불일치 위험이 거의 없어요.
- **데이터 갱신 후 즉시 캐시 사용 가능**: 데이터를 쓴 직후 바로 읽기 요청이 들어와도, 캐시에서 최신 데이터를 즉시 제공할 수 있습니다.

**단점:**

- **데이터 쓰기 작업의 응답 시간 지연**: 캐시와 데이터베이스 **두 곳에 순차적으로 또는 병렬로 쓰기 작업을 해야 하므로**, 쓰기 작업의 전반적인 응답 시간이 길어질 수 있습니다. 특히 데이터베이스 쓰기
  지연이 발생하면 클라이언트 응답에도 직접적인 영향을 미칩니다.
- **성능 부담 증가**: 쓰기 작업이 빈번한 환경에서는 매번 두 곳에 데이터를 써야 하므로 시스템의 성능 부담이 증가할 수 있습니다.

**코드 예제 (Java):**

아래 예제는 카테고리 저장 시 `Write-through` 패턴을 사용하여 데이터베이스에 저장한 후, 전체 카테고리 구조 캐시를 즉시 업데이트하는 방식입니다.

```java

@Transactional
public void saveWriteThrough(CategoryRequest request) {
    try {
        create(request); // 데이터 베이스 신규 카테고리 저장
        updateCacheCategories(); // 캐시 업데이트 메서드 호출
    } catch (Exception e) {
        log.error("Failed to save category with Write-through: {}", e.getMessage(), e);
    }
}

private void updateCacheCategories() {
    try {
        List<CategoryResponse> categories = findAll();

        if (!categories.isEmpty()) {
            String cacheCategories = JsonUtil.toJson(categories);
            redisTemplate.opsForValue().set(CACHE_KEY_CATEGORY, cacheCategories);
        }
    } catch (Exception e) {
        log.error("Error updating cache key {}: {}", CACHE_KEY_CATEGORY, e.getMessage());
    }
}

private void create(CategoryRequest request) {
    Category.CategoryBuilder category = Category.builder().name(request.getName());

    if (!ObjectUtils.isEmpty(request.getParentCategoryId())) {
        Category parentCategory = getCategory(request.getParentCategoryId());
        category.parentCategory(parentCategory);
    }

    categoryRepository.save(category.build());
}
```

**Write-back (라이트-백)**

**설명:**

**Write-back (라이트-백)** 패턴은 **데이터 쓰기 요청 시, 먼저 캐시에만 데이터를 업데이트하고, 원본 데이터 소스(데이터베이스)에는 나중에 비동기적으로 업데이트를 반영**하는 전략이에요. 쓰기 성능을
극대화하는 데 초점을 맞춥니다.

- **데이터 쓰기 흐름:**
    1. 클라이언트가 데이터 변경을 요청하면, 애플리케이션은 **Redis 캐시에만 데이터를 빠르게 기록**하고, 즉시 클라이언트에게 "쓰기 성공" 응답을 보냅니다.
    2. 데이터베이스에 대한 실제 쓰기 작업은 별도의 스레드나 프로세스, 또는 메시지 큐 등을 통해 **나중에(비동기적으로)** 수행됩니다. 이때, 여러 쓰기 요청을 모아서 한 번에 데이터베이스에 반영하는 *
       *배치(Batch) 처리** 방식으로 구현될 수도 있습니다.

**장점:**

- **최고의 쓰기 성능 제공**: 데이터를 캐시에만 기록하고 즉시 응답하므로, 클라이언트에게 매우 빠른 응답 속도를 제공합니다. 데이터베이스의 쓰기 지연에 영향을 받지 않습니다.
- **데이터베이스 부하 완화**: 데이터베이스로의 쓰기 요청을 모아서 처리하거나 부하가 적은 시간에 처리할 수 있어 데이터베이스의 부하를 효과적으로 줄일 수 있습니다.

**단점:**

- **캐시 장애 시 데이터 손실 가능성**: 데이터베이스에 아직 기록되지 않고 캐시에만 존재하는 데이터가 있는 동안, **캐시 서버에 장애가 발생하면 해당 데이터가 영구적으로 손실될 수 있는 치명적인 위험**이
  있습니다.
- **데이터 일관성 문제**: 캐시에는 최신 데이터가 있지만, 데이터베이스에는 아직 반영되지 않은 데이터가 있을 수 있으므로 **일시적인 데이터 불일치**가 발생합니다. 다른 시스템이 데이터베이스에서 직접 데이터를
  조회할 경우 오래된 데이터를 가져갈 수 있습니다.
- **복잡한 동기화 및 복구 로직**: 비동기 쓰기 작업이 실패하거나 캐시 서버가 다운되었을 때 데이터 일관성을 유지하고 데이터를 복구하기 위한 로직이 복잡해집니다.

**코드 예제 :**

아래 예제는 카테고리 저장 시 `Write-back` 패턴을 사용하여 캐시에 먼저 저장한 후, `@Async`를 활용하여 비동기적으로 데이터베이스에 저장하는 방식입니다.

```java

@Transactional
public void saveWriteBack(CategoryRequest request) {
    try {
        // 1. 캐시에서 카테고리 구조 데이터 조회 시도
        String cachedCategories = redisTemplate.opsForValue().get(CACHE_KEY_CATEGORY);

        List<CategoryResponse> categories = new ArrayList<>();

        // 2. 캐싱 데이터가 있다면 캐싱 데이터 불러오기
        if (!ObjectUtils.isEmpty(cachedCategories)) {
            categories = JsonUtil.fromJsonList(cachedCategories, CategoryResponse.class);
        }

        // 3. 캐시에 새로운 카테고리 데이터 추가
        CategoryResponse newCacheCategory = CategoryResponse.builder()
                .name(request.getName())
                .childCategories(new ArrayList<>())
                .build();

        categories.add(newCacheCategory);

        // 4. Redis에 우선 저장
        String cacheCategories = JsonUtil.toJson(categories);
        redisTemplate.opsForValue().set(CACHE_KEY_CATEGORY, cacheCategories);

        // 5. 데이터베이스 저장 작업은 비동기로 처리
        saveToDatabaseAsync(request);

    } catch (Exception e) {
        log.error("Write-back 패턴 저장 실패: {}", e.getMessage());
    }
}

@Async
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void saveToDatabaseAsync(CategoryRequest request) {
    try {
        create(request);
    } catch (Exception e) {
        log.error("비동기 DB 저장 실패: {}", e.getMessage(), e);
    }
}

private void create(CategoryRequest request) {
    Category.CategoryBuilder category = Category.builder().name(request.getName());

    if (!ObjectUtils.isEmpty(request.getParentCategoryId())) {
        Category parentCategory = getCategory(request.getParentCategoryId());
        category.parentCategory(parentCategory);
    }

    categoryRepository.save(category.build());
}
```

### 캐싱 전략 요약 비교

| 전략                | 데이터 일관성                     | 성능                    | 주요 사용 사례                                           |
|-------------------|-----------------------------|-----------------------|----------------------------------------------------|
| **Cache-aside**   | **중간** (적절한 무효화/TTL 필요)     | **읽기 성능 최적화**         | 읽기 요청이 압도적으로 많은 애플리케이션 (뉴스, 블로그, 게시판, 검색 결과)       |
| **Write-through** | **강함** (캐시와 DB 항상 동기화)      | **쓰기 성능 저하 가능성**      | 데이터 일관성이 매우 중요한 애플리케이션 (금융 거래, 재고 관리)              |
| **Write-back**    | **약함** (일시적 불일치, 데이터 손실 위험) | **쓰기 성능 최적화** (가장 빠름) | 쓰기 요청이 빈번하고, 데이터 일관성이 즉시 필요하지 않은 경우 (로그 수집, 게임 세션) |

각 캐싱 전략은 애플리케이션의 특정 요구사항에 따라 선택되어야 합니다. 데이터의 읽기/쓰기 빈도, 데이터 일관성에 대한 허용 수준, 그리고 시스템의 복잡성을 고려하여 가장 적합한 전략을 적용하는 것이 중요합니다.

---

## Redis 성능 최적화

Redis는 탁월한 성능을 자랑하는 인메모리 데이터 저장소이지만, 그 잠재력을 최대한 활용하고 안정적인 운영을 위해서는 **적절한 최적화 전략**이 필수적이에요. 특히 메모리 사용량 관리와 성능 모니터링은 Redis
운영의 핵심이라고 할 수 있습니다.

### 만료 시간 설정 (TTL: Time To Live)

Redis의 **TTL (Time To Live)** 기능은 Redis에 저장된 각 `키(Key)`에 **유효 기간을 설정**하는 메커니즘이에요. 키에 TTL이 설정되면, 해당 시간이 지나면 Redis는 자동으로 그
키와 관련된 데이터를 메모리에서 삭제합니다.

- **왜 필요한가요?**:
    - **메모리 효율성**: 불필요하거나 더 이상 사용되지 않는 오래된 데이터를 자동으로 제거하여 Redis 서버의 메모리 사용량을 효과적으로 줄일 수 있습니다. 이는 제한된 메모리 자원을 효율적으로 관리하는
      데 매우 중요해요.
    - **데이터 일관성 보조**: 캐시된 데이터가 원본 데이터와 불일치하는 "데이터 불일치(Stale Data)" 문제를 완화하는 데 도움을 줍니다. TTL이 지나면 캐시된 데이터가 자동으로 삭제되므로, 다음
      요청 시 원본 데이터 소스에서 최신 데이터를 다시 가져오게 되기 때문이죠.
    - **간단한 휘발성 데이터 관리**: 세션 정보, 임시 토큰, 특정 시간 동안만 유효한 알림 등 휘발성 데이터를 쉽게 관리할 수 있습니다.

**사용 방법:**

TTL은 키를 생성할 때 함께 설정하거나, 이미 존재하는 키에 나중에 추가할 수도 있어요.

**Redis 명령어:**

- **`SET key value EX seconds`**: `key`를 `value`로 설정하면서 `seconds`초 후에 자동으로 만료되도록 설정합니다.

    ```java
    SET mykey "hello" EX 300  # mykey를 "hello"로 설정하고 5분(300초) 후 만료
    ```

- **`SETEX key seconds value`**: `SET key value EX seconds`와 동일한 역할을 하는 약어 명령어입니다.

    ```java
    SETEX mykey 300 "hello"   # mykey를 "hello"로 설정하고 5분(300초) 후 만료
    ```

- **`EXPIRE key seconds`**: 이미 존재하는 `key`에 `seconds`초의 만료 시간을 설정합니다. (만약 이미 만료 시간이 있다면 업데이트됩니다.)

    ```java
    EXPIRE session:user:123 3600 # session:user:123 키에 1시간(3600초)의 만료 시간 설정
    ```

- **`PEXPIRE key milliseconds`**: `EXPIRE`와 동일하지만, 만료 시간을 밀리초(milliseconds) 단위로 설정합니다.

    ```java
    PEXPIRE temp_data 5000 # temp_data 키를 5초(5000밀리초) 후 만료
    ```

- **`TTL key`**: `key`의 남은 만료 시간(초 단위)을 반환합니다.
    - `2`: 키가 존재하지 않거나 이미 만료된 경우
    - `1`: 키는 존재하지만 만료 시간이 설정되지 않은 경우 (영구 저장)
    - 양수: 남은 만료 시간 (초)

    ```java
    TTL mykey # mykey의 남은 만료 시간 확인
    ```

- **`PTTL key`**: `TTL`과 동일하지만, 남은 만료 시간(밀리초 단위)을 반환합니다.
- **`PERSIST key`**: `key`에 설정된 만료 시간을 제거하여 해당 키를 영구 저장 상태로 만듭니다.

    ```java
    PERSIST temp_data # temp_data 키의 만료 시간을 제거
    ```

**코드 예제 :**

아래 예제는 `redisUtils`에서 데이터를 저장할 때 TTL을 함께 설정하는 메서드를 보여줍니다.

| **인수**               | **설명**                 | **예시 값**               |
|----------------------|------------------------|------------------------|
| `CACHE_KEY_CATEGORY` | 저장할 **키** (`String`)   | `"category:structure"` |
| `cacheCategories`    | 저장할 **값** (`String`)   | `"[{...}]"`            |
| `ttl` (또는 `timeout`) | **지속 시간의 값** (`long`)  | `1`                    |
| `timeUnit`           | **시간 단위** (`TimeUnit`) | `TimeUnit.HOURS`       |

```java
// TTL 설정하여 저장
redisTemplate.opsForValue().

set(CACHE_KEY_CATEGORY, cacheCategories, 1,TimeUnit.HOURS);
```

### LRU (Least Recently Used) 및 LFU (Least Frequently Used) 정책

Redis는 인메모리 저장소이므로, `maxmemory` 설정으로 지정된 **최대 메모리 용량**에 도달했을 때 추가적인 데이터를 저장하려면 **기존의 일부 데이터를 삭제(Eviction)**해야 합니다. 이때 어떤
데이터를 삭제할지 결정하는 기준이 바로 **캐시 제거 정책(Eviction Policy)**이에요. LRU와 LFU는 가장 널리 사용되는 두 가지 정책입니다.

- **`maxmemory` 설정**: Redis가 사용할 수 있는 최대 메모리 용량을 지정하는 설정입니다. 이 용량을 초과하면 `maxmemory-policy`에 따라 데이터를 제거하거나 쓰기 작업을
  거부합니다.코드 스니펫

    ```jsx
    docker exec -it redis-server redis-cli
    ```

    ```java
    CONFIG SET maxmemory 512mb # Redis가 최대 512MB 메모리를 사용하도록 설정
    ```

**LRU (Least Recently Used) 정책:**

- **설명**: **가장 오랫동안 사용되지 않은(참조되지 않은) 데이터를 우선적으로 제거**하는 정책이에요. 최근에 사용된 데이터는 다시 사용될 가능성이 높다는 가설에 기반합니다.
- **특징**:
    - 웹 페이지 캐시, 사용자 세션, 최근 본 상품 목록 등 **시간이 지남에 따라 가치가 떨어지는 데이터**에 적합해요.
    - 대부분의 캐싱 시스템에서 기본 또는 가장 흔하게 사용되는 정책입니다.
- **설정 예시**: `maxmemory-policy allkeys-lru`

**LFU (Least Frequently Used) 정책:**

- **설명**: **사용 빈도(참조 횟수)가 가장 낮은 데이터를 우선적으로 제거**하는 정책이에요. 오랫동안 사용되지 않았어도 자주 사용되는 데이터라면 유지하고, 최근에 사용되었더라도 사용 빈도가 낮으면
  제거합니다.
- **특징**:
    - **자주 접근되는 '핫' 데이터**를 메모리에 오래 유지하는 데 효과적이에요.
    - 예를 들어, 어떤 데이터는 특정 시점에만 집중적으로 사용되고 이후에는 거의 사용되지 않는 반면, 다른 데이터는 지속적으로 꾸준히 사용될 때 LFU가 LRU보다 더 효율적일 수 있습니다.
- **설정 예시**: `maxmemory-policy allkeys-lfu`

**기타 주요 `maxmemory-policy` 설정:**

- **`noeviction`**: 메모리 제한에 도달하면 새로운 쓰기 요청을 거부하고 오류를 반환합니다. 데이터 손실을 절대 허용하지 않을 때 사용됩니다. (기본값)
- **`allkeys-random`**: 모든 키 중에서 무작위로 제거합니다.
- **`volatile-lru` / `volatile-lfu` / `volatile-ttl`**: `EXPIRE` 명령어로 만료 시간이 설정된 키(volatile keys)에 대해서만 LRU/LFU/TTL 기반으로
  제거합니다. 만료 시간이 없는 키는 제거하지 않습니다.
- **`volatile-random`**: 만료 시간이 설정된 키 중에서 무작위로 제거합니다.

**설정 방법 (Redis `redis.conf` 파일 또는 `CONFIG SET` 명령):**

Redis 서버의 `redis.conf` 파일을 직접 수정하거나, Redis CLI에서 `CONFIG SET` 명령어를 사용하여 런타임에 정책을 변경할 수 있어요.

- **`redis.conf` 파일에 추가/수정:**

    ```java
    # 최대 메모리 512MB 설정
    maxmemory 512mb
    
    # 모든 키에 대해 LRU 정책 사용 (가장 보편적)
    maxmemory-policy allkeys-lru 
    
    # 또는 모든 키에 대해 LFU 정책 사용 (사용 빈도 기반)
    # maxmemory-policy allkeys-lfu
    
    # 또는 만료 시간이 설정된 키에 대해서만 LRU 사용
    # maxmemory-policy volatile-lru
    
    # 또는 메모리 가득 차면 쓰기 거부 (데이터 손실 없음)
    # maxmemory-policy noeviction
    ```

- **Redis CLI에서 런타임 변경:**

    ```java
    CONFIG SET maxmemory-policy allkeys-lru     # 모든 키에 대해 LRU 정책으로 즉시 변경
    CONFIG SET maxmemory-policy volatile-lfu    # 만료 시간이 설정된 키에만 LFU 사용
    ```

**Redis 명령어 (현재 정책 확인):**

현재 Redis 서버에 어떤 캐시 제거 정책이 적용되어 있는지 확인하는 명령어입니다.

```java
CONFIG GET
maxmemory-policy
```

**출력 예시:**

```java
1)"maxmemory-policy"
        2)"allkeys-lru"
```

TTL과 LRU/LFU와 같은 캐시 제거 정책은 Redis 메모리 관리에 있어 매우 중요합니다. 애플리케이션의 데이터 특성과 접근 패턴을 면밀히 분석하여 가장 적합한 TTL 값과 `maxmemory-policy`를
설정하는 것이 Redis 성능을 최적화하고 안정적인 서비스를 유지하는 핵심 전략이 됩니다.