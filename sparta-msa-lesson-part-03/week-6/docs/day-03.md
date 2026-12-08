# 3일차. **트랜잭션 격리 수준 실습**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 트랜잭션 격리 수준의 개념과 종류를 이해하고, 이를 활용해 동시성 문제를 해결하는 방법을 배웁니다. 

먼저 트랜잭션의 ACID 원칙을 복습하며, 격리 수준이 데이터 정합성과 시스템 성능에 미치는 영향을 살펴봅니다. `Read Uncommitted`, `Read Committed`, `Repeatable Read`,
`Serializable` 등 네 가지 격리 수준의 특징과 동작 방식을 학습하며, 각각이 Dirty Read, Non-Repeatable Read, Phantom Read와 같은 동시성 문제에 어떤 영향을 미치는지
분석합니다.

이를 바탕으로 적절한 격리 수준을 설정해 동시성 문제를 해결하는 방법을 익히고, MySQL 실습을 통해 각 격리 수준에서 발생하는 문제를 재현하고 해결 과정을 경험함으로써 데이터 정합성을 유지하는 실질적인 기술을
습득합니다.

</aside>

## 1. Dirty Read 재현 및 해결 가이드

이론으로만 보던 데이터베이스 격리 수준을 실제 Spring 애플리케이션에서 어떻게 적용하고 테스트하는지 알아봅니다. `@Transactional`의 `isolation` 속성을 사용하여 Dirty Read를 직접
경험하고, 해결책을 코드로 검증합니다.

### Part 1. 서비스 계층 코드 상세 분석

단순히 코드를 실행하는 것을 넘어, `@Transactional` 어노테이션이 MySQL과 같은 데이터베이스의 **MVCC(Multi-Version Concurrency Control)** 메커니즘과 결합하여 어떻게
격리 수준을 보장하는지 그 원리를 이해하는 데 초점을 맞춥니다.

<aside>
💡

**배경지식: MVCC와 Undo Log**

현대적인 데이터베이스(MySQL InnoDB, PostgreSQL 등)는 동시성 문제를 해결하기 위해 **MVCC**라는 기술을 사용합니다.

- **Undo Log**: 어떤 데이터가 `UPDATE`될 때, 데이터베이스는 기존 데이터를 바로 덮어쓰는 대신, **변경 전의 원래 데이터를 'Undo Log'라는 별도의 공간에 기록**해둡니다. 일종의 '버전
  관리' 또는 '변경 이력'입니다.
- **스냅샷 (Snapshot)**: 트랜잭션이 데이터를 읽을 때, 데이터베이스는 이 Undo Log를 활용하여 특정 시점의 일관된 데이터 버전(스냅샷)을 제공합니다.

</aside>

동시성 문제를 테스트하기 위해 특별히 설계된 서비스 메서드들의 역할을 자세히 살펴보겠습니다.

**1. 재고 변경 및 강제 롤백 메서드**

이 메서드는 한 트랜잭션(Thread A)이 데이터를 변경한 후, 다른 트랜잭션(Thread B)이 접근할 수 있도록 잠시 대기했다가, 작업을 최종적으로 취소(롤백)하는 상황을 시뮬레이션합니다.

```java

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductIsolationService {

    private final EntityManager entityManager;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    public void updateStockAndForceRollback(Long productId, int newStock) {
        // 1. 상품을 조회하고 재고를 변경합니다.
        Product product = productRepository.findById(productId).orElseThrow();
        log.info("Thread A: 재고를 " + product.getStock() + "에서 " + newStock + "으로 변경 시도");
        product.setStock(newStock);

        // 2. DB 세션에 변경사항을 즉시 반영(flush)합니다.
        // COMMIT은 아니지만, DB에 UPDATE 쿼리를 보내 변경사항이 적용되게 합니다.
        productRepository.saveAndFlush(product);

        // 3. 다른 트랜잭션이 이 'COMMIT되지 않은' 데이터를 읽을 시간을 줍니다.
        try {
            Thread.sleep(5000); // 5초 대기
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 4. 의도적으로 트랜잭션을 롤백합니다.
        log.info("Thread A: 작업을 롤백합니다.");
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
    }
}
```

- **`@Transactional`**: 이 메서드가 하나의 트랜잭션으로 동작하게 합니다.
- **`saveAndFlush()`**: JPA의 영속성 컨텍스트에 있는 변경 내용을 데이터베이스에 즉시 동기화합니다. 이 시점에 `UPDATE` 쿼리가 DB로 전송됩니다.
- **`Thread.sleep()`**: Dirty Read를 발생시킬 수 있는 '위험한 시간'을 인위적으로 만듭니다.
- **`setRollbackOnly()`**: 메서드가 정상적으로 끝나더라도 트랜잭션이 `COMMIT`되지 않고 반드시 `ROLLBACK`되도록 설정하여, "실패한 트랜잭션" 상황을 만듭니다.

**2. 재고 조회 메서드 (격리 수준별)**

두 개의 다른 격리 수준으로 동일한 데이터를 조회하는 메서드를 준비합니다.

```java
// Dirty Read를 허용하는 메서드
@Transactional(isolation = Isolation.READ_UNCOMMITTED)
public int getStockWithDirtyRead(Long productId) {
    System.out.println("Thread B: READ_UNCOMMITTED 트랜잭션에서 재고 조회 시도");
    Product product = productRepository.findById(productId).orElseThrow();
    return product.getStock();
}

// Dirty Read를 방지하는 메서드
@Transactional(isolation = Isolation.READ_COMMITTED)
public int getStockWithReadCommitted(Long productId) {
    System.out.println("Thread B: READ_COMMITTED 트랜잭션에서 재고 조회 시도");
    Product product = productRepository.findById(productId).orElseThrow();
    return product.getStock();
}
```

- **`isolation = Isolation.READ_UNCOMMITTED`**: 이 트랜잭션은 다른 트랜잭션이 아직 `COMMIT`하지 않은 데이터도 읽을 수 있도록 허용합니다.
- **`isolation = Isolation.READ_COMMITTED`**: 이 트랜잭션은 오직 `COMMIT`으로 최종 확정된 데이터만 읽도록 제한합니다.

**`getStockWithDirtyRead()` 실행 시:**

1. `@Transactional(isolation = Isolation.READ_UNCOMMITTED)` 어노테이션을 통해 Spring 트랜잭션 관리자는 현재 스레드의 데이터베이스 커넥션 격리 수준을
   `READ UNCOMMITTED`로 설정합니다.
2. `productRepository.findById()`가 실행되면, 이 트랜잭션은 다른 트랜잭션의 `COMMIT` 여부를 전혀 신경 쓰지 않습니다.
3. 데이터베이스 테이블의 데이터 블록에 있는 **가장 최신 버전의 데이터를 그대로** 읽어옵니다. `트랜잭션 A`가 `stock`을 10으로 변경하고 `flush`한 상태이므로, 그 값(`10`)이 그대로
   반환됩니다.
4. **결론**: 이 격리 수준은 Undo Log를 참조하여 '커밋된 버전'을 찾는 과정을 생략하므로 속도는 빠르지만, 더티 리드에 완전히 노출됩니다.

### Part 2. 🤢 Dirty Read 문제 재현 및 테스트

이제 두 개의 스레드를 사용하여 동시에 위 서비스 메서드들을 호출하고, `READ_UNCOMMITTED` 수준에서 Dirty Read가 발생하는 것을 직접 확인합니다.

`ProductServiceTest.java`

```java

@SpringBootTest
class ProductServiceTest {

    @Autowired
    private ProductService productService;
    @Autowired
    private ProductRepository productRepository;

    @Test
    @DisplayName("READ_UNCOMMITTED에서는 Dirty Read가 발생한다")
    void testDirtyReadAllowed() throws InterruptedException {
        // Given: 초기 재고는 20
        Long productId = 1L;

        // Thread A: 재고를 10으로 바꾸고 롤백 예정
        Thread threadA = new Thread(() -> {
            productService.updateStockAndForceRollback(productId, 10);
        });

        // Thread B: Thread A가 작업하는 도중에 재고 조회
        Thread threadB = new Thread(() -> {
            try {
                // Thread A가 재고를 변경할 시간을 줌
                Thread.sleep(1000);
                int stock = productService.getStockWithDirtyRead(productId);
                System.out.println(">>>> Dirty Read 발생: 읽은 재고 = " + stock);
                Assertions.assertEquals(10, stock); // 10이라는 더티 데이터를 읽었는지 확인
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // When
        threadA.start();
        threadB.start();
        threadA.join();
        threadB.join();

        // Then: Thread A가 롤백되었으므로 최종 재고는 원상 복구되어야 함
        Product finalProduct = productRepository.findById(productId).orElseThrow();
        System.out.println(">>>> 최종 실제 재고 = " + finalProduct.getStock());
        Assertions.assertEquals(20, finalProduct.getStock());
    }
}
```

1. **Thread A**가 `updateStockAndForceRollback`을 실행, DB에 `stock`을 `10`으로 `UPDATE`하는 쿼리를 보낸 후 5초 대기에 들어갑니다.
2. 1초 후 **Thread B**가 `getStockWithDirtyRead`를 실행합니다. 격리 수준이 `READ_UNCOMMITTED`이므로, Thread A가 아직 `COMMIT`하지 않은 값, 즉 `10`
   을 그대로 읽어옵니다.
3. 콘솔에 `>>>> Dirty Read 발생: 읽은 재고 = 10` 이 출력되고, 테스트 단언문 `assertEquals(10, stock)`이 성공합니다.
4. Thread A의 대기가 끝나고 트랜잭션이 **롤백**됩니다.
5. 최종적으로 데이터베이스의 재고는 원래 값인 `20`으로 돌아옵니다.
6. `트랜잭션 B`는 결국 존재하지 않았던 '유령 데이터'를 읽은 셈이 됩니다.

### Part 3. ✅ Dirty Read 문제 해결 및 테스트

이번에는 조회 트랜잭션(Thread B)의 격리 수준을 `READ_COMMITTED`로 변경하여 Dirty Read가 방지되는 것을 확인합니다.

`ProductServiceTest.java`

```java

@SpringBootTest
class ProductServiceTest {
    // ... 이전 테스트 코드와 동일한 의존성 주입

    @Test
    @DisplayName("READ_COMMITTED에서는 Dirty Read가 방지된다")
    void testDirtyReadPrevented() throws InterruptedException {
        // Given: 초기 재고는 20
        Long productId = 1L;

        // Thread A: 재고를 10으로 바꾸고 롤백 예정
        Thread threadA = new Thread(() -> {
            productService.updateStockAndForceRollback(productId, 10);
        });

        // Thread B: Thread A가 작업하는 도중에 재고 조회
        Thread threadB = new Thread(() -> {
            try {
                // Thread A가 재고를 변경할 시간을 줌
                Thread.sleep(1000);
                int stock = productService.getStockWithReadCommitted(productId);
                System.out.println(">>>> Read Committed: 읽은 재고 = " + stock);
                Assertions.assertEquals(20, stock); // 원래 데이터를 읽었는지 확인
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // When
        threadA.start();
        threadB.start();
        threadA.join();
        threadB.join();

        // Then: 최종 재고는 당연히 원상 복구되어야 함
        Product finalProduct = productRepository.findById(productId).orElseThrow();
        System.out.println(">>>> 최종 실제 재고 = " + finalProduct.getStock());
        Assertions.assertEquals(20, finalProduct.getStock());
    }
}
```

`READ COMMITTED`는 MVCC와 Undo Log를 적극적으로 활용하여 데이터 정합성을 보장합니다.

**1단계: `트랜잭션 A`의 `updateStockAndForceRollback()` 실행**

```java
// ...
product.setStock(10);
productRepository.

saveAndFlush(); // UPDATE 쿼리가 DB로 전송됨
// ...
```

- **DB 내부 동작**:
    1. `product` 테이블의 `id=1`인 행의 `stock` 컬럼에 새로운 값 `10`을 씁니다.
    2. 이와 동시에, 변경 전의 원래 값 `20`을 **Undo Log** 영역에 기록합니다. 이 Undo Log에는 "이 변경은 `트랜잭션 A`에 의해 발생했으며 아직 커밋되지 않았다"는 정보가 포함됩니다.

**2단계: `트랜잭션 B`의 `getStockWithReadCommitted()` 실행**

```java

@Transactional(isolation = Isolation.READ_COMMITTED)
public int getStockWithReadCommitted(Long productId) {
    // ...
    Product product = productRepository.findById(productId).orElseThrow();
    // ...
}
```

- **DB 내부 동작**:
    1. Spring은 이 메서드를 위해 커넥션의 격리 수준을 `READ COMMITTED`로 설정합니다.
    2. `트랜잭션 B`가 `id=1`인 행을 읽으려고 시도합니다.
    3. 데이터베이스는 해당 행의 최신 버전이 **아직 커밋되지 않은 `트랜잭션 A`에 의해 수정되었다**는 사실을 인지합니다.
    4. `READ COMMITTED` 원칙에 따라, 커밋되지 않은 데이터를 반환할 수 없습니다. 따라서 데이터베이스는 이 행과 연결된 **Undo Log를 참조**하러 갑니다.
    5. Undo Log에서 가장 최근에 **커밋된 버전**의 데이터를 찾습니다. 그 값은 바로 원래 값인 `20`입니다.
    6. 결과적으로 `트랜잭션 B`에게 `20`이라는 값을 반환합니다.

**3단계: `트랜잭션 A`의 `ROLLBACK`**

```java
// ...
TransactionAspectSupport.currentTransactionStatus().

setRollbackOnly();
// 메서드 종료 시 롤백 발생
```

- **DB 내부 동작**:
    1. `트랜잭션 A`가 롤백되면, 데이터베이스는 Undo Log에 기록해 둔 원래 값(`20`)을 사용하여 `product` 테이블의 데이터를 원상 복구합니다.
    2. `stock`이 `10`으로 변경되었던 기록은 최종적으로 무효화됩니다.

---

## 2. Non-Repeatable Read 재현 및 해결 가이드

이 가이드에서는 한 트랜잭션 내에서 데이터의 일관성이 깨지는 **Non-Repeatable Read** 문제를 Spring Boot 환경에서 직접 재현하고, `REPEATABLE READ` 격리 수준으로 해결하는
방법을 실습합니다.

<aside>
💡

**Spring `@Transactional`과 AOP 프록시**

우리가 Spring에서 `@Transactional`이 붙은 메서드를 호출할 때, 실제로는 우리가 만든 `ProductService` 객체를 직접 호출하는 것이 아닙니다. Spring은 애플리케이션 실행 시점에 *
*AOP(관점 지향 프로그래밍)** 기술을 이용해 `ProductService`를 감싸는 **프록시(Proxy) 객체**를 만듭니다.

**호출 흐름:**`테스트 코드` → `ProductService 프록시 객체` → `실제 ProductService 객체`

이 프록시 객체가 바로 트랜잭션 관리의 핵심입니다.

1. **메서드 호출 전 (Before)**: 프록시는 트랜잭션을 시작합니다. 데이터베이스 커넥션을 가져와 `setAutoCommit(false)`를 설정하고, 우리가 지정한 격리 수준(
   `SET TRANSACTION ISOLATION LEVEL ...`)을 커넥션에 적용합니다.
2. **메서드 실행**: 프록시는 실제 `ProductService`의 메서드를 호출합니다.
3. **메서드 호출 후 (After)**:
    - 메서드가 성공적으로 끝나면, 프록시는 트랜잭션을 `COMMIT`합니다.
    - 예외가 발생하면, 프록시는 트랜잭션을 `ROLLBACK`합니다.

</aside>

### Part 1. 서비스 계층 코드 작성 및 분석

`Non-Repeatable Read`는 **하나의 트랜잭션 내에서** 두 번의 읽기 작업이 발생하는 상황을 전제합니다. 따라서 이 시나리오를 명확하게 테스트하기 위해, 두 번의 읽기 및 중간 대기 과정을 **하나의
트랜잭션 메서드** 안에 정의합니다.

**`ProductService.java`**

```java

@Service
@RequiredArgsConstructor
public class ProductIsolationService {

    private final ProductRepository productRepository;

    /**
     * Non-Repeatable Read를 재현하는 메서드
     * (격리 수준: READ_COMMITTED)
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void demonstrateNonRepeatableRead(Long productId) {
        // 1. 첫 번째 데이터 조회
        Product product1 = productRepository.findById(productId).orElseThrow();
        System.out.println("Thread A - First Read: Stock = " + product1.getStock());

        // 2. 다른 트랜잭션이 데이터를 변경할 시간을 줌
        try {
            Thread.sleep(4000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 3. 동일 트랜잭션 내에서 데이터 다시 조회
        Product product2 = productRepository.findById(productId).orElseThrow();
        System.out.println("Thread A - Second Read: Stock = " + product2.getStock());

        // 4. 두 조회 결과가 다른지 확인
        if (product1.getStock() != product2.getStock()) {
            System.out.println(">>>> Non-Repeatable Read가 발생했습니다!");
        }
    }

    /**
     * Non-Repeatable Read를 방지하는 메서드
     * (격리 수준: REPEATABLE_READ)
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void demonstrateRepeatableRead(Long productId) {
        // 위와 로직은 동일하지만, 격리 수준만 다름
        Product product1 = productRepository.findById(productId).orElseThrow();
        System.out.println("Thread A - First Read: Stock = " + product1.getStock());

        try {
            Thread.sleep(4000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Product product2 = productRepository.findById(productId).orElseThrow();
        System.out.println("Thread A - Second Read: Stock = " + product2.getStock());

        if (product1.getStock() == product2.getStock()) {
            System.out.println(">>>> Repeatable Read가 보장되었습니다!");
        }
    }

    /**
     * 재고를 업데이트하고 즉시 커밋하는 간단한 트랜잭션 메서드
     */
    @Transactional
    public void updateStock(Long productId, int newStock) {
        Product product = productRepository.findById(productId).orElseThrow();
        System.out.println("Thread B: 재고를 " + newStock + "으로 변경하고 커밋합니다.");
        product.setStock(newStock);
        // 메서드가 종료되면서 변경 사항이 COMMIT됨
    }
}
```

### Part 2. 😵 Non-Repeatable Read 문제 재현 (`READ_COMMITTED`)

`READ_COMMITTED` 격리 수준에서 한 트랜잭션이 진행되는 도중, 다른 트랜잭션에 의해 `COMMIT`된 변경 사항이 그대로 읽히는 현상을 테스트합니다.

**`ProductServiceTest.java`**

```java

@SpringBootTest
class ProductServiceTest {

    @Autowired
    private ProductService productService;
    @Autowired
    private ProductRepository productRepository;

    // 테스트 전 데이터 초기화
    @BeforeEach
    void setUp() {
        Product product = productRepository.findById(1L).orElseGet(() -> new Product("상품1", 20));
        product.setStock(20);
        productRepository.save(product);
    }

    @Test
    @DisplayName("READ_COMMITTED에서는 Non-Repeatable Read가 발생한다")
    void testNonRepeatableReadAllowed() throws InterruptedException {
        // Given: 초기 재고는 20
        Long productId = 1L;

        // Thread A: 데이터를 두 번 읽는 긴 트랜잭션
        Thread threadA = new Thread(() -> {
            productService.demonstrateNonRepeatableRead(productId);
        });

        // Thread B: 중간에 데이터를 수정하는 짧은 트랜잭션
        Thread threadB = new Thread(() -> {
            try {
                Thread.sleep(1000); // Thread A가 첫 번째 읽기를 수행할 때까지 대기
                productService.updateStock(productId, 5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // When
        threadA.start();
        threadB.start();
        threadA.join();
        threadB.join();

        // Then: 최종 재고는 5가 되어야 함
        Product finalProduct = productRepository.findById(productId).orElseThrow();
        Assertions.assertEquals(5, finalProduct.getStock());
    }
}
```

1. **Thread A**가 `demonstrateNonRepeatableRead` 메서드를 실행하며 `READ_COMMITTED` 트랜잭션을 시작합니다.
2. 첫 번째 `SELECT`를 통해 `stock`이 `20`임을 읽고 출력한 후, 4초 대기에 들어갑니다.
3. 1초 후 **Thread B**가 `updateStock` 메서드를 실행합니다. `stock`을 `5`로 변경하고 `COMMIT`까지 완료합니다. 이제 데이터베이스의 실제 값은 `5`입니다.
4. Thread A의 대기가 끝나고, **같은 트랜잭션 내에서** 두 번째 `SELECT`를 실행합니다.
5. `READ_COMMITTED` 수준은 **쿼리를 실행하는 시점**의 최신 `COMMIT`된 데이터를 읽으므로, Thread B가 변경한 `5`를 읽어옵니다.
6. **결과**: 콘솔에 `First Read: 20`, `Second Read: 5`가 출력되며, 하나의 트랜잭션 안에서 데이터 일관성이 깨지는 **Non-Repeatable Read가 명확하게 재현됩니다.**

<aside>
💡

**`demonstrateNonRepeatableRead()` 실행 시 내부 흐름**

1. **`[Thread A]`** `productService.demonstrateNonRepeatableRead()` 호출.
    - **`[프록시]`** `READ_COMMITTED` 격리 수준으로 트랜잭션(이하 `Tx-A`)을 시작합니다.
2. **`[Thread A]`** 첫 번째 `SELECT` 쿼리 실행.
    - **`[DB]`** 현재 커밋된 최신 값인 `stock=20`을 반환합니다. `First Read` 로그가 출력됩니다.
3. **`[Thread A]`** `Thread.sleep(4000)` 실행으로 4초간 대기 상태에 들어갑니다.
4. **`[Thread B]`** `productService.updateStock()` 호출.
    - **`[프록시]`** 새로운 트랜잭션(이하 `Tx-B`)을 시작합니다.
    - **`[DB]`** `stock`을 `5`로 `UPDATE`하고 `Tx-B`를 `COMMIT`합니다.
    - 이제 데이터베이스의 공식적인 최신 데이터는 `stock=5`가 되었습니다.
5. **`[Thread A]`** 대기에서 깨어나 두 번째 `SELECT` 쿼리 실행.
    - **`[DB]`** `Tx-A`는 아직 진행 중이지만, 격리 수준이 `READ_COMMITTED`이므로 **이 `SELECT` 쿼리가 실행되는 시점**의 최신 커밋된 데이터를 다시 읽습니다.
    - 방금 `Tx-B`가 커밋한 `stock=5`를 읽어옵니다. `Second Read` 로그가 출력됩니다.
6. **`[결과]`** 하나의 트랜잭션(`Tx-A`) 안에서 조회 결과가 `20` -> `5`로 달라지는 `Non-Repeatable Read`가 발생합니다.

</aside>

### Part 3. ✅ Non-Repeatable Read 문제 해결 (`REPEATABLE_READ`)

`REPEATABLE_READ` 격리 수준이 트랜잭션 시작 시점의 데이터 스냅샷을 기준으로 어떻게 데이터 일관성을 유지하는지 확인합니다.

**`ProductServiceTest.java`**

```java
// ... 이전 테스트 클래스에 이어서 작성 ...

@Test
@DisplayName("REPEATABLE_READ에서는 Non-Repeatable Read가 방지된다")
void testNonRepeatableReadPrevented() throws InterruptedException {
    // Given: 초기 재고는 20
    Long productId = 1L;

    // Thread A: REPEATABLE_READ로 데이터를 두 번 읽는 긴 트랜잭션
    Thread threadA = new Thread(() -> {
        productService.demonstrateRepeatableRead(productId);
    });

    // Thread B: 중간에 데이터를 수정하는 짧은 트랜잭션
    Thread threadB = new Thread(() -> {
        try {
            Thread.sleep(1000);
            productService.updateStock(productId, 5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    });

    // When
    threadA.start();
    threadB.start();
    threadA.join();
    threadB.join();

    // Then: 최종 재고는 5가 되어야 함
    Product finalProduct = productRepository.findById(productId).orElseThrow();
    Assertions.assertEquals(5, finalProduct.getStock());
}
```

1. **Thread A**가 `demonstrateRepeatableRead` 메서드를 실행하며 `REPEATABLE_READ` 트랜잭션을 시작합니다.
2. 이 때, 데이터베이스(MySQL InnoDB 기준)는 **트랜잭션 시작 시점의 데이터 스냅샷**을 생성합니다. 이 스냅샷 안에서 `stock`은 `20`입니다.
3. 첫 번째 `SELECT`는 이 스냅샷을 참조하여 `stock`이 `20`임을 읽고 출력한 후, 대기에 들어갑니다.
4. 1초 후 **Thread B**가 `updateStock`을 실행하여 실제 데이터베이스의 `stock`을 `5`로 변경하고 `COMMIT`합니다.
5. Thread A의 대기가 끝나고, **같은 트랜잭션 내에서** 두 번째 `SELECT`를 실행합니다.
6. `REPEATABLE_READ` 수준은 실제 데이터가 아닌, **트랜잭션 시작 시에 만들어 둔 자신만의 스냅샷**을 계속 참조합니다. 따라서 스냅샷에 저장된 값인 `20`을 다시 읽어옵니다.
7. **결과**: 콘솔에 `First Read: 20`, `Second Read: 20`이 출력됩니다. 다른 트랜잭션의 변경과 상관없이 일관된 데이터를 읽음으로써 **Non-Repeatable Read가 완벽하게
   방지되었습니다.**

<aside>
💡

**`demonstrateRepeatableRead()` 실행 시 내부 흐름**

1. **`[Thread A]`** `productService.demonstrateRepeatableRead()` 호출.
    - **`[프록시]`** `REPEATABLE_READ` 격리 수준으로 트랜잭션(이하 `Tx-A`)을 시작합니다.
    - **`[DB]`** 이 순간, **`Tx-A`만을 위한 데이터베이스 스냅샷을 생성**합니다. 이 스냅샷 세상에서는 `stock`이 `20`입니다.
2. **`[Thread A]`** 첫 번째 `SELECT` 쿼리 실행.
    - **`[DB]`** 실제 DB가 아닌, 방금 생성한 **스냅샷**을 참조하여 `stock=20`을 반환합니다. `First Read` 로그가 출력됩니다.
3. **`[Thread A]`** `Thread.sleep(4000)` 실행으로 4초간 대기합니다.
4. **`[Thread B]`** `productService.updateStock()` 호출.
    - **`[프록시]`** 새로운 트랜잭션(`Tx-B`)을 시작합니다.
    - **`[DB]`** **실제 데이터베이스**의 `stock`을 `5`로 `UPDATE`하고 `COMMIT`합니다. 실제 DB 값은 `5`이지만, 이 변경은 `Tx-A`의 스냅샷에 영향을 주지 못합니다.
5. **`[Thread A]`** 대기에서 깨어나 두 번째 `SELECT` 쿼리 실행.
    - **`[DB]`** `Tx-A`는 여전히 자신의 격리 수준 규칙에 따라 **실제 DB를 보지 않고, 트랜잭션 시작 시에 만들어 둔 자신만의 스냅샷**을 다시 참조합니다.
    - 스냅샷 속의 `stock` 값은 변함없이 `20`이므로, `20`을 반환합니다. `Second Read` 로그가 출력됩니다.
6. **`[결과]`** 하나의 트랜잭션(`Tx-A`) 안에서 조회 결과가 `20` -> `20`으로 동일하게 유지됩니다. `Non-Repeatable Read`가 완벽하게 방지되었습니다.

</aside>

---

## 3. Phantom Read 재현 및 해결 가이드

이 가이드에서는 `REPEATABLE READ` 격리 수준마저도 막지 못할 수 있는 **Phantom Read** 문제를 재현하고, `SERIALIZABLE` 격리 수준이 어떻게 데이터의 일관성을 완벽하게 보장하는지
실습합니다.

<aside>
💡

**잠금(Lock)의 종류**

데이터베이스는 동시성을 제어하기 위해 다양한 종류의 잠금을 사용합니다.

- **레코드 잠금 (Record Lock)**: **특정 하나의 행(Row)**에만 거는 잠금입니다. `UPDATE`나 `DELETE` 시에 사용되어 Non-Repeatable Read를 방지하는 데 도움을
  줍니다.
- **갭 잠금 (Gap Lock)**: 데이터 행과 행 사이의 '**간격**'에 거는 잠금입니다. 이 간격에 새로운 데이터가 `INSERT`되는 것을 막는 역할을 합니다.
- **넥스트 키 잠금 (Next-Key Lock)**: **레코드 잠금과 갭 잠금을 합친 것**으로, 특정 행과 그 이전 간격까지 함께 잠급니다. (MySQL InnoDB의 `REPEATABLE READ`에서
  사용됨)
- **범위 잠금 / 서술 잠금 (Range Lock / Predicate Lock)**: `WHERE` 절에 사용된 **조건(범위) 전체**를 잠그는 가장 강력한 잠금입니다.

</aside>

### Part 1. 서비스 계층 코드 작성 및 분석

`REPEATABLE READ`는 MVCC 스냅샷을 기반으로 동작하지만, 데이터 일관성을 위해 **읽는 데이터에 넥스트 키 잠금(Next-Key Lock)을 사용**합니다. 하지만 이 잠금 방식의 특성 때문에 특정
**범위**를 조회하는 상황에서 Phantom Read가 발생할 수 있습니다. 따라서 `findAllByStockGreaterThan(..)` 같은 범위 조회 쿼리를 사용하여, 한 트랜잭션 내에서 조회 결과의 개수가
달라지는 현상을 테스트합니다.

**`ProductService.java`**

```java

@Service
@RequiredArgsConstructor
public class ProductIsolationService {

    private final ProductRepository productRepository;

    /**
     * Phantom Read를 재현하는 메서드
     * (격리 수준: REPEATABLE_READ)
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void demonstratePhantomRead() {
        // 1. 첫 번째 범위 조회
        List<Product> products1 = productRepository.findAllByStockGreaterThan(5);
        System.out.println("Thread A - First Read: " + products1.size() + " products found.");

        // 2. 다른 트랜잭션이 데이터를 INSERT할 시간을 줌
        try {
            Thread.sleep(4000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 3. 동일 트랜잭션 내에서 다시 범위 조회
        List<Product> products2 = productRepository.findAllByStockGreaterThan(5);
        System.out.println("Thread A - Second Read: " + products2.size() + " products found.");

        if (products1.size() != products2.size()) {
            System.out.println(">>>> Phantom Read가 발생했습니다!");
        }
    }

    /**
     * Phantom Read를 방지하는 메서드
     * (격리 수준: SERIALIZABLE)
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void demonstrateSerializable() {
        // 위와 로직은 동일하지만, 격리 수준만 다름
        List<Product> products1 = productRepository.findAllByStockGreaterThan(5);
        System.out.println("Thread A - First Read: " + products1.size() + " products found.");

        try {
            Thread.sleep(4000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        List<Product> products2 = productRepository.findAllByStockGreaterThan(5);
        System.out.println("Thread A - Second Read: " + products2.size() + " products found.");

        if (products1.size() == products2.size()) {
            System.out.println(">>>> Phantom Read가 방지되었습니다!");
        }
    }

    /**
     * 조건에 맞는 신상품을 추가하고 즉시 커밋하는 메서드
     */
    @Transactional
    public void insertNewProduct(String name, int stock) {
        System.out.println("Thread B: 재고(" + stock + ")를 가진 신상품 추가 시도");
        Product product = new Product(name, stock);
        productRepository.save(product);
        System.out.println("Thread B: 신상품 추가 및 커밋 완료");
    }
}
```

### Part 2. 👻 Phantom Read 문제 재현 (`REPEATABLE_READ`)

MySQL의 기본 격리 수준인 `REPEATABLE_READ`에서 Phantom Read가 어떻게 발생하는지 테스트합니다.

**`ProductServiceTest.java`**

```java

@SpringBootTest
class ProductServiceTest {
    @Autowired
    private ProductService productService;
    @Autowired
    private ProductRepository productRepository;

    // 테스트 전 데이터 초기화 (stock > 5 인 상품 2개)
    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        productRepository.save(new Product("기존상품A", 10));
        productRepository.save(new Product("기존상품B", 15));
        productRepository.save(new Product("재고부족상품", 3));
    }

    @Test
    @DisplayName("REPEATABLE_READ에서는 Phantom Read가 발생할 수 있다")
    void testPhantomReadOccurs() throws InterruptedException {
        // Thread A: 특정 범위의 데이터를 두 번 읽는 긴 트랜잭션
        Thread threadA = new Thread(() -> {
            productService.demonstratePhantomRead();
        });

        // Thread B: 중간에 그 범위에 해당하는 데이터를 추가하는 트랜잭션
        Thread threadB = new Thread(() -> {
            try {
                Thread.sleep(1000);
                productService.insertNewProduct("유령신상품", 20); // stock > 5 조건 만족
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // When
        threadA.start();
        threadB.start();
        threadA.join();
        threadB.join();
    }
}
```

1. **Thread A**가 `demonstratePhantomRead`를 실행, `REPEATABLE_READ` 트랜잭션을 시작하고 `stock > 5`인 상품을 조회합니다. **결과는 2개**입니다. 그 후
   4초 대기합니다.
2. 1초 후 **Thread B**가 `insertNewProduct`를 실행합니다. `stock`이 20인 신상품(조건 만족)을 `INSERT`하고 `COMMIT`합니다.
3. Thread A의 대기가 끝나고, **같은 트랜잭션 내에서** 동일한 `SELECT` 쿼리를 다시 실행합니다.
4. **결과**: MySQL의 `REPEATABLE_READ`는 개별 행의 값 변경은 스냅샷으로 막아주지만, **새로운 행의 추가**는 막지 못하는 경우가 많습니다. 따라서 두 번째 조회 시, Thread B가
   추가한 '유령신상품'이 **결과에 포함되어 3개가 조회**됩니다. `Phantom Read`가 발생했습니다.

<aside>
💡

**`demonstratePhantomRead()` 실행 시 내부 흐름**

1. **`[Thread A]`** `REPEATABLE READ` 트랜잭션을 시작하고 `SELECT * FROM products WHERE stock > 5`를 실행합니다.
    - **`[DB]`**:
        1. `stock > 5` 조건을 만족하는 `id=1`(stock=10), `id=2`(stock=15) 두 행을 찾습니다.
        2. 이 두 행에 **레코드 잠금**을 설정하여 다른 트랜잭션이 이 행들을 수정/삭제하지 못하게 합니다.
        3. 동시에, 조회된 행들 주변의 **간격에 갭 잠금**을 겁니다. 하지만 조회 범위의 **'끝'** 너머에는 잠금이 걸리지 않는 경우가 있어, 이 허점을 통해 새로운 데이터가 들어올 수 있습니다.

2. **`[Thread B]`** `insertNewProduct` 트랜잭션을 실행합니다.
    - **`[DB]`**: `id=3`, `stock=20`인 데이터를 `INSERT`하려고 합니다. 이 데이터는 `트랜잭션 A`가 잠근 간격의 **바깥쪽**에 삽입될 수 있으므로, 잠금 대기 없이
      `INSERT`와 `COMMIT`이 성공합니다.

3. **`[Thread A]`** 대기에서 깨어나 두 번째 `SELECT`를 실행합니다.
    - **`[DB]`**: `트랜잭션 A`는 동일한 `WHERE` 조건으로 다시 테이블을 스캔합니다. 이때, `트랜잭션 B`가 방금 커밋한 `id=3` 행이 새롭게 발견됩니다.
    - **`[결과]`**: MVCC 스냅샷 규칙과 잠금 규칙의 상호작용으로 인해, 기존 행은 그대로 유지되면서도 새로 추가된 '유령' 행이 결과에 포함되어 `Phantom Read`가 발생합니다.

</aside>

### Part 3. ✅ Phantom Read 문제 해결 (`SERIALIZABLE`)

가장 높은 격리 수준인 `SERIALIZABLE`이 **범위 잠금(Range Lock)**을 통해 어떻게 Phantom Read를 원천적으로 차단하는지 확인합니다.

**`ProductServiceTest.java`**

```java
// ... 이전 테스트 클래스에 이어서 작성 ...

@Test
@DisplayName("SERIALIZABLE에서는 Phantom Read가 방지된다")
void testPhantomReadPrevented() throws InterruptedException {
    // Thread A: SERIALIZABLE로 특정 범위를 두 번 읽는 긴 트랜잭션
    Thread threadA = new Thread(() -> {
        productService.demonstrateSerializable();
    });

    // Thread B: 중간에 데이터를 추가하려고 시도
    Thread threadB = new Thread(() -> {
        try {
            Thread.sleep(1000);
            // 이 메서드는 Thread A가 끝날 때까지 대기(block) 상태에 빠짐
            productService.insertNewProduct("유령신상품", 20);
        } catch (Exception e) {
            // DB에 따라 LockWaitTimeoutException 등이 발생할 수 있음
            System.err.println("Thread B: 헉! 락 때문에 작업을 못했어요! " + e.getMessage());
        }
    });

    // When
    threadA.start();
    threadB.start();
    threadA.join();
    threadB.join();
}
```

1. **Thread A**가 `demonstrateSerializable`을 실행, `SERIALIZABLE` 트랜잭션을 시작합니다.
2. 첫 번째 `SELECT`가 `stock > 5` 조건을 읽는 순간, 데이터베이스는 조회된 2개의 행뿐만 아니라 **`stock` 컬럼의 `5` 초과 범위 전체에 잠금(Range Lock)을 겁니다.**
3. 1초 후 **Thread B**가 `insertNewProduct`를 실행하여 `stock=20`인 상품을 `INSERT`하려고 시도합니다.
4. `20`은 `> 5` 범위 안에 속하므로, Thread A가 걸어둔 **범위 잠금에 막혀 `INSERT` 쿼리가 실행되지 못하고 대기(Block) 상태에 빠집니다.** 콘솔에는 "신상품 추가 시도" 로그만
   찍히고 멈춰있게 됩니다.
5. Thread A의 4초 대기가 끝나고 두 번째 `SELECT`를 실행합니다. 당연히 아무런 변화가 없었으므로 **결과는 2개**로 동일합니다.
6. Thread A의 트랜잭션이 `COMMIT`되면, 그제서야 범위 잠금이 해제되고 대기하던 Thread B의 `INSERT`가 실행됩니다.
7. **결과**: `SERIALIZABLE` 격리 수준은 마치 두 트랜잭션을 **순서대로 실행**시킨 것처럼 만들어, `Phantom Read`를 완벽하게 방지하고 데이터 정합성을 보장합니다. 단, 이러한 강력한
   잠금은 동시성을 크게 저하시킬 수 있어 신중하게 사용해야 합니다.

<aside>
💡

**`demonstrateSerializable()` 실행 시 내부 흐름**

1. **`[Thread A]`** `SERIALIZABLE` 트랜잭션을 시작하고 `SELECT * FROM products WHERE stock > 5`를 실행합니다.
    - **`[프록시]`**: Spring 프록시가 `SET TRANSACTION ISOLATION LEVEL SERIALIZABLE` 명령으로 DB 커넥션의 격리 수준을 설정합니다.
    - **`[DB]`**: `SELECT` 쿼리가 실행되는 순간, `stock` 컬럼의 인덱스에서 **`5`보다 큰 모든 범위에 '벽'을 치는 것처럼 범위 잠금**을 설정합니다. 이는 현재 존재하는 행들뿐만
      아니라, **미래에 삽입될 수 있는 모든 잠재적 공간까지** 포함합니다.

2. **`[Thread B]`** `insertNewProduct` 트랜잭션을 실행하여 `stock=20`인 데이터를 `INSERT`하려고 시도합니다.
    - **`[DB]`**: `INSERT` 하려는 데이터의 `stock` 값(`20`)이 `트랜잭션 A`가 설정한 **잠긴 범위(`> 5`)** 안에 있다는 것을 확인합니다.
    - `트랜잭션 A`가 잠금을 해제할 때까지 `트랜잭션 B`의 `INSERT` 작업은 **실행이 차단되고 '잠금 대기(Lock Wait)' 상태**에 빠집니다.

3. **`[Thread A]`** 대기에서 깨어나 두 번째 `SELECT`를 실행합니다.
    - **`[DB]`**: 잠금으로 인해 어떠한 데이터 변화도 없었으므로, 첫 번째 조회와 완벽하게 동일한 결과(2개 행)를 반환합니다.

4. **`[Thread A]`** 메서드가 종료되고 프록시가 `COMMIT`을 실행합니다.
    - **`[DB]`**: `COMMIT`이 완료되면 `stock > 5` 범위에 걸려있던 **범위 잠금이 해제됩니다.**

5. **`[Thread B]`** 잠금이 풀리자마자 대기하고 있던 `INSERT` 작업이 마침내 실행되고 `COMMIT`됩니다.

6. **`[결과]`**: `SERIALIZABLE`은 마치 모든 트랜잭션을 한 줄로 세워 순서대로 실행하는 것과 같은 결과를 보장합니다. 이로 인해 동시성은 떨어지지만, 데이터 정합성은 가장 완벽하게 지킬 수
   있습니다.

</aside>

- **`REPEATABLE READ`**: "내가 보고 있는 **이 데이터들**은 바꾸지 마!" 라고 선언하는 것과 같습니다. (하지만 새로운 데이터가 끼어드는 것은 막지 못할 수 있음)
- **`SERIALIZABLE`**: "내가 보고 있는 **이 조건(범위)에 해당하는 곳**은 아무도 건드리지 마!" 라고 선언하는 것과 같습니다. (새로운 데이터의 진입 자체를 원천 봉쇄)

대부분의 애플리케이션에서는 `READ_COMMITTED`나 `REPEATABLE_READ`로 충분하지만, 자금 정산, 재고 집계 등 **단 하나의 오차도 허용할 수 없는 중요한 배치 작업**에서는
`SERIALIZABLE` 격리 수준의 사용을 신중하게 고려해야 합니다.