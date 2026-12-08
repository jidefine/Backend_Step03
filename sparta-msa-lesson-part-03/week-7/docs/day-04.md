# 4일차. **롤백 전략과 외부 API 연동**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 3일차에서 배운 커밋과 롤백의 개념을 바탕으로, 데이터 정합성을 유지하는 방법을 배웁니다. 트랜잭션에서 발생할 수 있는 예외 상황과 그에 따른 롤백 전략을 학습하며, `rollbackFor`와 `noRollbackFor` 옵션을 활용해 특정 예외 처리 방식을 설정하는 방법을 익힙니다. 트랜잭션 롤백과 커밋 관리의 실제 사례를 코드로 구현하며, 대량 데이터 처리와 예외 처리 전략이 어떻게 적용되는지 실습을 통해 확인합니다.

</aside>

## **1. 트랜잭션 롤백 전략**

트랜잭션은 데이터베이스 작업을 하나의 논리적 단위로 묶는 것입니다. 이 단위 내의 모든 작업이 성공적으로 완료되면 **커밋(Commit)**되어 변경 사항이 영구 저장됩니다. 만약 작업 중 하나라도 실패하면 **
롤백(Rollback)**을 통해 모든 변경 사항이 작업 이전의 상태로 되돌아갑니다. 이는 **데이터의 정합성과 무결성**을 지키기 위한 핵심 장치입니다.

Spring은 이 롤백 동작을 **예외(Exception)**를 기반으로 결정합니다. 예외의 종류에 따라 기본 동작이 달라집니다.

### 1.1 Spring의 기본 롤백 규칙: 체크 vs 언체크 예외

Spring 트랜잭션은 예외를 **체크(Checked) 예외**와 **언체크(Unchecked) 예외**로 구분하여 다르게 처리합니다.

**언체크 예외 (Unchecked Exception)**

- **정의**: `RuntimeException`을 상속하는 모든 예외. 컴파일러가 예외 처리를 강제하지 않습니다.
- **예시**: `NullPointerException`, `IllegalArgumentException`, `IndexOutOfBoundsException` 등.
- **Spring의 기본 동작**: **트랜잭션을 자동으로 롤백합니다. ✅**
- **이유**: 언체크 예외는 주로 시스템 오류나 심각한 논리적 결함으로 간주되므로, 데이터의 일관성을 위해 작업을 즉시 중단하고 원상 복구하는 것이 안전하기 때문입니다.

**체크 예외 (Checked Exception)**

- **정의**: `Exception`을 상속하지만 `RuntimeException`은 상속하지 않는 예외. 컴파일러가 `try-catch`나 `throws`를 통한 예외 처리를 강제합니다.
- **예시**: `IOException`, `SQLException`, `ClassNotFoundException` 등.
- **Spring의 기본 동작**: **트랜잭션을 롤백하지 않고 커밋합니다. ❌**
- **이유**: 체크 예외는 예측 가능하고 복구 가능한 상황으로 간주될 때가 많습니다. 예를 들어, '이미 처리된 주문'과 같은 비즈니스 예외는 시스템 오류가 아니므로, 개발자가 해당 상황을 인지하고 명시적으로
  롤백 여부를 결정하도록 유도합니다.

<aside>
💡

**왜 체크 예외는 롤백하지 않을까?**
Spring의 기본 롤백 정책은 단순한 규칙이 아닌, 예외의 성격에 대한 설계 철학을 담고 있습니다.

- **언체크 예외 (Unchecked Exception) = 복구 불가능한 시스템 오류** 🐞
  Spring은 `NullPointerException`, `ArrayIndexOutOfBoundsException`과 같은 언체크 예외를 **예상치 못한 버그**나 **치명적인 시스템 오류**로 간주합니다. 이런
  상황에서는 데이터 정합성이 깨졌을 가능성이 높으므로, 더 이상의 작업을 중단하고 즉시 **모든 것을 원상 복구(롤백)**하는 것이 가장 안전한 선택입니다.
- **체크 예외 (Checked Exception) = 예측 가능하고 처리 가능한 상황** 🤔
  반면, `IOException`이나 개발자가 직접 정의한 `NotEnoughStockException` 같은 체크 예외는 **예측 가능한 예외적 비즈니스 시나리오**로 봅니다. 이는 시스템의 버그가 아니라, '
  재고 부족', '파일 없음'과 같이 비즈니스 흐름상 발생할 수 있는 하나의 '사건'입니다. Spring은 이 '사건'을 어떻게 처리할지(커밋할지, 롤백할지)에 대한 **결정권을 개발자에게 위임**하는 것입니다.
  따라서 명시적인 설정 없이는 롤백을 수행하지 않습니다.

</aside>

### 1.2 롤백 규칙 커스터마이징: `rollbackFor` & `noRollbackFor`

Spring은 `@Transactional` 애너테이션의 속성을 통해 기본 롤백 규칙을 재정의할 수 있는 강력한 기능을 제공합니다.

**`rollbackFor`: 체크 예외를 롤백시키기**

기본적으로 롤백되지 않는 **체크 예외**가 발생했을 때 강제로 트랜잭션을 롤백시키고 싶을 때 사용합니다.

**상황**: 상품 가격을 업데이트할 때, 가격이 음수이면 비즈니스 로직상 오류이므로 작업을 롤백해야 한다. 이 규칙을 `CustomCheckedException`이라는 체크 예외로 정의해 봅시다.

**예제 코드:**

```java
// ProductService.java
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    /**
     * 체크 예외(CustomCheckedException)가 발생하면, rollbackFor에 의해 트랜잭션이 롤백됩니다.
     */
    @Transactional(rollbackFor = CustomCheckedException.class)
    public void updateProductPrice(Long productId, BigDecimal newPrice) throws CustomCheckedException {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));

        log.info("상품 가격을 {}에서 {}로 변경 시도.", product.getPrice(), newPrice);
        product.setPrice(newPrice);
        productRepository.save(product); // 변경 사항을 우선 DB에 반영

        // 예외 발생 조건: 음수 가격은 허용하지 않음 (체크 예외)
        if (newPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new CustomCheckedException("가격은 음수가 될 수 없습니다.");
        }
    }
}

// CustomCheckedException.java (Checked Exception)
public class CustomCheckedException extends Exception {
    public CustomCheckedException(String message) {
        super(message);
    }
}
```

위 코드에서 `updateProductPrice` 메서드는 `CustomCheckedException`이 발생하면, `@Transactional(rollbackFor = ...)` 설정에 따라 진행 중이던 모든 DB
변경 사항(가격 업데이트)을 취소하고 롤백합니다.

**`noRollbackFor`: 언체크 예외 롤백 막기**

기본적으로 롤백되는 **언체크 예외**가 발생했음에도 불구하고, 트랜잭션을 **커밋**하고 싶을 때 사용합니다. (주의해서 사용해야 하는 기능입니다.)

**상황**: 재고 차감 시 재고 부족(`IllegalArgumentException`)이 발생하더라도, 관련 로그를 다른 테이블에 기록하는 작업 등은 성공적으로 커밋하고 싶을 경우.

**예제 코드:**

```java
// ProductService.java
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    /**
     * 언체크 예외(IllegalArgumentException)가 발생해도 noRollbackFor 설정 때문에 트랜잭션이 롤백되지 않습니다.
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void reduceProductStockNoRollback(Long productId, int quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));

        // 이 예제에서는 예외 발생 전 다른 DB 작업을 수행했다고 가정합니다.
        // ex) logRepository.save(new Log("재고 차감 시도..."));

        // 재고 부족 시 IllegalArgumentException 발생 (언체크 예외)
        if (product.getStock() < quantity) {
            throw new IllegalArgumentException("재고가 부족합니다.");
        }

        product.reduceStock(quantity);
        productRepository.save(product);
    }
}
```

위 코드에서 `reduceProductStockNoRollback` 메서드는 재고 부족으로 `IllegalArgumentException`이 발생하더라도, 트랜잭션 관리자는 롤백을 시도하지 않고 커밋을
진행합니다. (예외 발생 전 수행된 DB 작업이 있다면 그대로 저장됩니다.)

**테스트 코드로 검증하기**

작성한 트랜잭션 전략이 의도대로 동작하는지 테스트 코드를 통해 반드시 검증해야 합니다.

```java
// ProductExceptionTest.java
@SpringBootTest
class ProductExceptionTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductRepository productRepository;

    @Test
    @DisplayName("체크 예외 발생 시 rollbackFor 설정으로 트랜잭션이 롤백된다")
    void testRollbackForCheckedException() {
        // given: 초기 데이터 준비
        Long productId = 1L;
        Product originalProduct = productRepository.findById(productId).orElseThrow();
        BigDecimal originalPrice = originalProduct.getPrice();

        // when & then: 음수 가격 업데이트 시도 -> CustomCheckedException 발생을 기대
        assertThrows(CustomCheckedException.class, () -> {
            productService.updateProductPrice(productId, new BigDecimal("-1000"));
        });

        // then: 롤백이 정상적으로 수행되어 가격이 원래대로 복구되었는지 확인
        Product productAfterRollback = productRepository.findById(productId).orElseThrow();
        assertEquals(originalPrice, productAfterRollback.getPrice());
        log.info("롤백 후 가격: {}, 정상 복구됨.", productAfterRollback.getPrice());
    }
}
```

---

## 2. 반드시 알아야 할 주요 함정 (Critical Pitfalls) ⚠️

### **2.1 예외를 삼키면 롤백되지 않는다**

`@Transactional`이 롤백을 수행하려면 **예외가 메서드 밖으로 던져져야 합니다.** `try-catch` 블록으로 예외를 잡고 아무것도 하지 않으면, Spring의 트랜잭션 관리자는 예외 발생을 인지하지
못해 정상적으로 커밋을 진행합니다.

**잘못된 예제:**

```java

@Transactional
public void process() {
    try {
        throw new RuntimeException("심각한 오류!");
    } catch (RuntimeException e) {
        // 예외를 잡고 던지지 않으면(삼키면), 트랜잭션 관리자는 이를 인지하지 못함
        log.error("오류를 내부적으로 처리하고 넘어갑니다.");
        // 결과: 트랜잭션이 롤백되지 않고 커밋됨!
    }
}
```

**해결책**: `catch` 블록에서 예외를 다시 던지거나(`throw e;`), `TransactionAspectSupport`를 사용하여 프로그래밍 방식으로 롤백을 설정해야 합니다.

---

## **3. 트랜잭션과 외부 API 연동**

### **3.1 외부 시스템 호출 시 트랜잭션의 동작 이해**

트랜잭션 내부에서 외부 API를 호출하는 경우, 데이터 정합성을 유지하면서 트랜잭션의 성공 여부를 관리하는 것이 중요합니다. 외부 API 호출은 네트워크를 통해 이루어지므로, 데이터베이스 작업과는 다른 특성을
가집니다.

**트랜잭션과 외부 API 호출의 관계**

1. **트랜잭션 내 API 호출**:
    - 트랜잭션 내부에서 외부 API를 호출하면, 네트워크 오류나 외부 시스템의 장애로 인해 전체 트랜잭션이 실패할 수 있습니다.
    - 예를 들어, 결제 API 호출 후 데이터베이스에 주문 정보를 저장하는 작업이 실패하면, 결제와 주문 간 데이터 불일치 문제가 발생할 수 있습니다.
2. **API 호출 실패 시 데이터 정합성 문제**:
    - API 호출이 실패했을 때, 이미 수행된 데이터베이스 작업이 롤백되지 않는다면 데이터 정합성이 깨질 수 있습니다.
    - 예를 들어, 결제는 성공했지만 주문 정보가 저장되지 않은 경우.
3. **분산 트랜잭션 관리의 어려움**:
    - 데이터베이스 트랜잭션과 외부 API 호출을 하나의 트랜잭션으로 관리하기는 어렵습니다.
    - 이를 해결하기 위해 보상 트랜잭션(Compensating Transaction)이나 이벤트 기반 시스템이 필요할 수 있습니다.

### **3.2 네트워크 오류 및 외부 시스템 장애 상황 고려**

외부 API 호출은 네트워크 상태에 의존하므로, 예기치 않은 오류나 장애 상황이 발생할 가능성이 높습니다. 이러한 상황에서 데이터 정합성을 유지하기 위해 추가적인 예외 처리 및 보완 작업이 필요합니다.

**1. 네트워크 오류**

- **문제**:
    - 네트워크 장애나 타임아웃으로 인해 API 호출이 실패하면, 데이터베이스에 이미 적용된 작업은 롤백되지 않을 수 있습니다.
    - 외부 API와 데이터베이스 간 상태 불일치가 발생할 가능성이 큽니다.
- **해결 방법**:
    - 네트워크 장애를 예상하고, API 호출 전후의 데이터베이스 상태를 관리하는 로직을 추가합니다.
    - API 호출 실패 시 데이터베이스 작업을 취소하거나, API 호출 성공 시 데이터베이스 작업을 수행하도록 순서를 조정합니다.

**2. 외부 시스템 장애**

- **문제**:
    - 외부 시스템(예: 결제 게이트웨이, 메시지 큐)이 다운되면, 트랜잭션 상태와 외부 작업 결과가 불일치할 수 있습니다.
    - 예: 결제 성공 후 주문 저장 중 실패하거나, 반대로 주문 저장 성공 후 결제 API 호출이 실패.
- **해결 방법**:
    - **보상 트랜잭션(Compensating Transaction)**:
        - API 호출 성공 이후 데이터베이스 작업이 실패하면, API 호출을 취소하는 로직을 추가합니다.
        - 예: 결제가 성공한 경우, 주문 저장 실패 시 결제를 취소하는 API 호출 수행.
    - **트랜잭션 내 API 호출 순서 조정**:
        - 데이터베이스 작업 후 외부 API를 호출하도록 설계하여, 데이터 정합성을 우선 보장합니다.
        - 예: 주문 저장 후 결제 API 호출.

**3. 타임아웃 및 예외 처리**

- **문제**:
    - API 호출이 무한 대기 상태에 빠지거나, 응답 시간이 과도하게 길어질 경우 트랜잭션이 불필요하게 오래 유지됩니다.
    - 이는 시스템 성능에 악영향을 미칩니다.
- **해결 방법**:
    - API 호출 시 타임아웃을 설정하여, 일정 시간이 지나면 작업을 강제로 중단합니다.
    - 타임아웃 발생 시 트랜잭션 롤백 또는 재시도 로직을 추가합니다.

**4. 재시도 로직 적용**

- **문제**:
    - 외부 API 호출 실패가 일시적인 네트워크 장애나 과부하로 발생하는 경우가 많습니다.
    - 즉각적인 실패 처리 대신 재시도를 통해 성공률을 높일 수 있습니다.
- **해결 방법**:
    - Spring의 `@Retryable` 어노테이션이나 Resilience4j 라이브러리를 활용하여 재시도 로직을 구현합니다.
    - 일정 횟수 재시도 후에도 실패하면 사용자 정의 예외를 던지고, 트랜잭션을 롤백합니다.


### **3.3 원자성 보장 전략: Transactional Outbox 패턴**

**"비즈니스 데이터 저장"과 "외부 호출 요청 기록"을 하나의 로컬 트랜잭션으로 묶고, 실제 외부 호출은 트랜잭션 밖에서 별도로 수행**하는 방식을 사용합니다. 이를 **Transactional Outbox 패턴**이라고 합니다.

**핵심 아이디어**

- 주문을 저장하는 트랜잭션 안에서, "결제 요청이 필요하다"는 사실을 같은 트랜잭션의 `outbox_event` 테이블에 함께 기록합니다.
- 두 저장 작업(주문, outbox 이벤트)은 **같은 트랜잭션**이므로 원자적으로 커밋되거나 함께 롤백됩니다. 즉, **주문이 성공적으로 커밋됐다면 결제 요청 기록도 반드시 함께 커밋되어 있음**이 DB 트랜잭션만으로 보장됩니다.
- 실제 결제 API 호출은 별도의 스케줄러(또는 메시지 발행기)가 `outbox_event` 테이블을 폴링하며 수행합니다. 호출이 실패하면 이벤트는 재시도 대상으로 남습니다.

**1. Outbox 테이블 설계**

```sql
CREATE TABLE outbox_event
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(64) NOT NULL UNIQUE, -- 외부 API 중복 호출을 막기 위한 키
    event_type      VARCHAR(50) NOT NULL,        -- 예: "PAYMENT_REQUEST"
    payload         JSON        NOT NULL,        -- 외부 API 호출에 필요한 데이터
    status          VARCHAR(20) NOT NULL,        -- READY, SENT, FAILED
    retry_count     INT         NOT NULL DEFAULT 0,
    created_at      DATETIME    NOT NULL,
    sent_at         DATETIME
);
```

**2. 주문 저장과 Outbox 기록을 같은 트랜잭션으로 묶기**

```java

@Entity
@Getter
@NoArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    private String eventType;

    @Lob
    private String payload;

    @Enumerated(EnumType.STRING)
    private OutboxStatus status;

    private int retryCount;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;

    @Builder
    public OutboxEvent(String idempotencyKey, String eventType, String payload) {
        this.idempotencyKey = idempotencyKey;
        this.eventType = eventType;
        this.payload = payload;
        this.status = OutboxStatus.READY;
        this.createdAt = LocalDateTime.now();
    }

    public void markSent() {
        this.status = OutboxStatus.SENT;
        this.sentAt = LocalDateTime.now();
    }

    public void markFailed() {
        this.status = OutboxStatus.FAILED;
        this.retryCount++;
    }
}
```

```java

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    // 주문 저장과 "결제 요청 기록"을 하나의 트랜잭션으로 묶는다.
    // 결제 API는 이 메서드 안에서 직접 호출하지 않는다.
    @Transactional
    public Order placeOrder(OrderRequest request) {
        Order order = orderRepository.save(Order.from(request));

        PaymentRequestPayload payload = new PaymentRequestPayload(order.getId(), order.getTotalPrice());
        OutboxEvent event = OutboxEvent.builder()
                .idempotencyKey("ORDER-" + order.getId()) // 주문 1건당 결제 요청은 1개로 고정
                .eventType("PAYMENT_REQUEST")
                .payload(toJson(payload))
                .build();
        outboxEventRepository.save(event);

        return order; // order와 event는 함께 커밋되거나, 함께 롤백된다.
    }

    private String toJson(PaymentRequestPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Outbox payload 직렬화 실패", e);
        }
    }
}
```

**3. 별도 프로세스에서 Outbox를 읽어 실제 API 호출**

```java

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final PaymentClient paymentClient; // 외부 결제 API FeignClient

    // DB 커밋과는 무관하게, 주기적으로 발행 대기 중인 이벤트를 확인하여 처리한다.
    @Scheduled(fixedDelay = 3000)
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository.findByStatus(OutboxStatus.READY);

        for (OutboxEvent event : events) {
            try {
                // idempotencyKey를 함께 전달하여, 재시도로 같은 요청이 두 번 들어와도
                // 외부 시스템이 중복 처리를 막을 수 있도록 한다.
                paymentClient.requestPayment(event.getIdempotencyKey(), event.getPayload());
                event.markSent();
            } catch (Exception e) {
                log.warn("결제 요청 발행 실패. idempotencyKey={}, retryCount={}",
                        event.getIdempotencyKey(), event.getRetryCount(), e);
                event.markFailed();
            }
        }
    }
}
```

**동작 원리 정리**

- **원자성의 단위가 바뀝니다.** "주문 저장 + 결제 API 호출"을 하나로 묶으려 하지 않고, "주문 저장 + 결제 요청 기록"만 하나의 로컬 트랜잭션으로 묶습니다. 이 범위는 둘 다 같은 DB 안에 있으므로 일반적인 `@Transactional`만으로 원자성이 보장됩니다.
- **외부 호출은 트랜잭션 밖에서 처리됩니다.** `OutboxEventPublisher`는 주문을 저장한 트랜잭션과 완전히 분리된 트랜잭션에서 동작하므로, 결제 API가 느리거나 실패하더라도 주문을 저장하는 트랜잭션을 오래 붙잡지 않습니다.
- **최소 1회 전달(at-least-once delivery)이 보장됩니다.** 발행이 실패하면 이벤트는 `FAILED` 상태로 남아 다음 스케줄 실행 때 다시 조회되어 재시도됩니다. 대신 같은 요청이 여러 번 전달될 수 있다는 의미이므로, `idempotencyKey`를 외부 API 호출에 함께 전달해 **외부 시스템이 중복 요청을 걸러낼 수 있도록** 설계하는 것이 필수입니다.

**4. 호출 순서 조정과 Outbox 패턴 비교**

| 전략 | 원자성 보장 방식 | 장점 | 단점 |
| --- | --- | --- | --- |
| 호출 순서 조정 (3.2) | DB 작업을 먼저 끝내고 그 다음 외부 호출을 수행 | 구현이 단순함 | 외부 호출 자체가 유실되면 복구 수단이 없음 |
| Transactional Outbox (3.3) | "호출 예정" 레코드를 비즈니스 데이터와 같은 트랜잭션으로 함께 커밋 | 호출 요청 자체가 DB 트랜잭션으로 보장되어 재시도로 복구 가능 | Outbox 테이블과 발행 프로세스가 추가로 필요하고, 멱등성 설계가 필수가 됨 |

트랜잭션 하나로 묶을 수 없는 두 시스템(DB, 외부 API) 사이의 정합성은 "즉시, 한 번에" 보장하는 대신 "반드시, 언젠가는" 보장하는 방향으로 설계하는 것이 핵심입니다. 4장의 Retry·타임아웃 전략은 이 Outbox 발행 프로세스에도 그대로 적용할 수 있습니다.

---

## **4. 트랜잭션 내 외부 API 호출 처리 전략**

### **4.1 Retry 기법 활용 (재시도 전략)**

Retry 기법은 외부 API 호출 시 발생하는 일시적인 네트워크 장애, 과부하, 타임아웃 등의 문제를 해결하기 위해 요청을 자동으로 재시도하는 방법입니다. 이를 통해 API 호출의 성공률을 높이고, 일시적인 실패로
인해 전체 트랜잭션이 실패하는 것을 방지합니다.

**Spring Retry 사용 예제**

Spring에서는 `@Retryable` 어노테이션을 사용하여 간단하게 재시도 로직을 구현할 수 있습니다.

```groovy
implementation 'org.springframework.retry:spring-retry'
```

```java

@EnableRetry // 추가 필요
@EnableAsync
@EnableFeignClients
@SpringBootApplication
public class ExamplePart3Application {

    public static void main(String[] args) {
        SpringApplication.run(ExamplePart3Application.class, args);
    }

}
```

```java

@Transactional
@Retryable(value = ServiceException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000))
public void save() {
    // ... 비즈니스 로직
    throw new ServiceException(ServiceExceptionCode.NOT_FOUND_PRODUCT); // retry 실행
}

```

1. **재시도 대상 예외**:
    - `value` 속성을 사용해 재시도 대상 예외를 지정합니다. 예제에서는 `RemoteException`이 발생하면 재시도를 수행합니다.
2. **최대 재시도 횟수**:
    - `maxAttempts` 속성을 통해 재시도를 몇 번 수행할지 설정합니다. 예제에서는 최대 3번까지 재시도를 수행합니다.
3. **재시도 간격**:
    - `@Backoff` 속성을 사용해 각 재시도 사이의 대기 시간을 설정합니다. 예제에서는 2초 간격으로 재시도를 수행합니다.
4. **실패 처리**:
    - 최대 재시도 횟수 내에서도 실패하면 최종적으로 `RemoteException`이 호출자에게 전달됩니다.

### **4.2 타임아웃 설정**

외부 API 호출이 무한 대기 상태에 빠지거나, 응답 시간이 지나치게 길어질 경우 전체 시스템의 성능이 저하될 수 있습니다. 이를 방지하기 위해 타임아웃 설정을 통해 일정 시간이 지나면 요청을 강제로 종료하는 방법을
사용합니다.

**FeignClient를 활용한 타임아웃 설정**

Spring Cloud FeignClient를 사용하는 경우, 타임아웃을 설정할 수 있습니다.

**설정 예제**:

```java

@Configuration
public class OpenFeignConfig {

    @Bean
    public Request.Options feignOptions() {
        return new Request.Options(
                10000, TimeUnit.MILLISECONDS,
                60000, TimeUnit.MILLISECONDS,
                true
        );
    }

    @Bean
    public Retryer feignRetryer() {
        return Retryer.NEVER_RETRY;
    }
}
```

---

## **5. 실습: 외부 서비스 호출이 포함된 트랜잭션 구현**

- 외부 API 호출이 포함된 트랜잭션을 구현합니다.
- 외부 서비스 호출 실패 시 트랜잭션이 정상적으로 롤백되는지 확인합니다.
- 데이터베이스와 외부 시스템 간 정합성을 유지하는 방법을 실습합니다.

**사전 준비 내용**

- 아래 파일을 다운로드 받아 실행하여 외부 서버 역활을 수행합니다.

  externelShop.zip

### **5.1 외부 API 응답 구조**

외부 API는 JSON 형태로 응답하며, 이를 매핑하기 위해 여러 중첩 클래스를 사용합니다.

- **ExternalProductResponse**: 최상위 응답 객체로, 성공 여부(`result`), 에러 정보(`ExternalError`), 그리고 상품 관련 메시지(`ExternalPage`)를
  포함합니다.
- **ExternalPage**: 실제 상품 목록(`contents`)과 페이징 정보(`ExternalPageable`)를 담고 있습니다.
- **ExternalResponse**: 개별 상품에 대한 상세 정보를 포함합니다.

예를 들어, API 응답은 다음과 같이 구성됩니다:

```groovy
@Getter
@Setter
@ToString
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ExternalProductResponse {

    private Boolean result;
    private ExternalError error;
    private ExternalPage message;

    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class ExternalError {
        private String errorCode;
        private String errorMessage;
    }

    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class ExternalPage {
        private List<ExternalResponse> contents;
        private ExternalPageable pageable;
    }

    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class ExternalPageable {
        private Long offset;
        private Long pageNumber;
        private Long pageSize;
        private Long pageElements;
        private Long totalPages;
        private Long totalElements;
        private boolean first;
        private boolean last;
    }

    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class ExternalResponse {
        Long id;
        String name;
        String description;
        BigDecimal price;
        Integer stock;
        LocalDateTime createdAt;
        LocalDateTime updatedAt;
    }
}

```

### **5.2 OpenFeign 클라이언트를 통한 API 호출**

외부 API와의 통신은 OpenFeign 클라이언트를 통해 이루어집니다.

인터페이스에서는 GET 요청 시 페이징 파라미터(`page`, `size`)를 전달하여 호출하도록 정의되어 있습니다.

```java

@EnableFeignClients
public class ExamplePart3Application {
    public static void main(String[] args) {
        SpringApplication.run(ExamplePart3Application.class, args);
    }
}
```

```groovy
@FeignClient(
        name = "external-product",
        url = "${external.external - shop.url}",
        configuration = OpenFeignConfig.class
)
public interface ExternalShopClient {

    @GetMapping("/products?page={page}&size={size}")
    ExternalProductResponse getProducts(@RequestParam("page") Integer page,
                                        @RequestParam("size") Integer size);
}
```

Feign 클라이언트는 별도의 설정 클래스를 통해 다음과 같이 구성됩니다.

```groovy
@Configuration
public class OpenFeignConfig {

    @Bean
    public Request.Options feignOptions() {
        return new Request.Options(
                10000, TimeUnit.MILLISECONDS,
                60000, TimeUnit.MILLISECONDS,
                true
        );
    }

    @Bean
    public Retryer feignRetryer() {
        return Retryer.NEVER_RETRY;
    }
}
```

주요 설정 내용은 다음과 같습니다.

- **ObjectMapper 설정**: Java Time 모듈을 등록해 날짜/시간 데이터를 처리하며, 직렬화 시 타임스탬프 대신 ISO 형식의 문자열을 사용합니다.
- **타임아웃 및 HTTP 클라이언트**: OkHttpClient를 사용하며, 연결 타임아웃 10초, 읽기 타임아웃 60초를 설정합니다.
- **재시도 정책**: Feign 자체의 재시도는 사용하지 않고(`Retryer.NEVER_RETRY`), 서비스 레이어에서 Spring의 `@Retryable`을 활용합니다.

### **5.3 외부 상품 데이터 저장 서비스 (ProductExternalService)**

외부 API에서 상품 데이터를 가져와 DB에 저장하는 두 가지 방식의 메소드가 존재합니다.

**단일 페이지 저장 메소드 (`save()`)**

- **API 호출**: `externalShopClient.getProducts(1, 10)`을 호출하여 페이지 번호 1, 크기 10의 상품 데이터를 요청합니다.
- **데이터 유효성 검사**: 응답 객체의 `message` 및 내부의 `contents`를 확인합니다. 만약 상품 데이터가 없으면 `ServiceException`을 발생시켜 트랜잭션 롤백을 유도합니다.
- **카테고리 조회**: 내부 DB에서 특정 카테고리(예제에서는 ID가 1인 카테고리)를 조회하며, 해당 카테고리가 존재하지 않을 경우 예외를 발생시킵니다.
- **상품 저장**: API 응답에 포함된 각 상품 데이터를 Product 엔티티로 변환한 후, 리스트에 담아 `productRepository.saveAll(products)`를 통해 DB에 저장합니다.

```groovy
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductExternalService {

    private final ExternalShopClient externalShopClient;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    @Retryable(value = DomainException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void save() {
        try {
            ExternalProductResponse responses = externalShopClient.getProducts(1, 10);
            log.info(responses.toString());

            List<ExternalResponse> contents = responses.getMessage().getContents();

            if (contents.isEmpty()) {
                throw new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT);
            }

            Category category = categoryRepository.findById(1L)
                    .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

            List<Product> products = new ArrayList<>();
            for (ExternalResponse externalProduct : contents) {
                products.add(Product.builder()
                        .name(externalProduct.getName())
                        .description(externalProduct.getDescription())
                        .stock(externalProduct.getStock())
                        .price(externalProduct.getPrice())
                        .category(category)
                        .build());
            }
            productRepository.saveAll(products);

        } catch (Exception error) {
            throw new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT);
        }
    }
```

- **트랜잭션 롤백**: `@Transactional` 덕분에 메소드 내의 모든 DB 작업은 하나의 트랜잭션으로 처리되며, 예외 발생 시 전체 트랜잭션이 롤백됩니다.
- **재시도 처리**: `@Retryable`을 사용하여 네트워크 문제 등으로 인해 `ServiceException`이 발생하면 최대 3회까지 재시도하며, 각 재시도 사이에 1초의 지연을 둡니다.

**전체 페이지 저장 메소드 (`saveAllExternalProducts()`)**

- **페이징 처리**: 초기 `page` 값을 0으로 설정한 후, while 루프를 사용하여 모든 페이지의 데이터를 순차적으로 가져옵니다.
- **페이지별 API 호출**: 각 반복마다 `externalShopClient.getProducts(page, pageSize)`를 호출하여 해당 페이지의 상품 데이터를 요청합니다.
- **응답 검증**: 응답 또는 그 내부의 `message`가 null인 경우 예외를 발생시켜 트랜잭션을 롤백합니다.
- **상품 데이터 변환 및 저장**: 각 페이지에서 받아온 상품 데이터를 Product 엔티티로 변환하여 DB에 저장합니다.
- **마지막 페이지 확인**: 응답의 `pageable` 정보를 확인해 마지막 페이지인지 판단하거나, 반환된 상품 수가 `pageSize`보다 적으면 마지막 페이지로 간주합니다.

```groovy
  @Transactional
@Retryable(value = DomainException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000))
public void saveAllExternalProducts() {
    int page = 0;
    int pageSize = 10;
    boolean lastPage = false;

    while (!lastPage) {
        ExternalProductResponse responses = externalShopClient.getProducts(page, pageSize);
        log.info("Response for page {}: {}", page, responses);

        if (responses == null || responses.getMessage() == null) {
            throw new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT);
        }

        List<ExternalProductResponse.ExternalResponse> contents = responses.getMessage()
                .getContents();

        if (contents == null || contents.isEmpty()) {
            break;
        }

        Category category = categoryRepository.findById(1L)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

        List<Product> products = new ArrayList<>();
        for (ExternalProductResponse.ExternalResponse externalProduct : contents) {
            Product product = Product.builder()
                    .name(externalProduct.getName())
                    .description(externalProduct.getDescription())
                    .stock(externalProduct.getStock())
                    .price(externalProduct.getPrice())
                    .category(category)
                    .build();
            products.add(product);
        }
        productRepository.saveAll(products);

        ExternalProductResponse.ExternalPageable pageable = responses.getMessage().getPageable();
        if (pageable != null) {
            lastPage = pageable.isLast();
        } else {
            lastPage = contents.size() < pageSize;
        }
        page++;
    }
}
```

- **반복 호출 및 페이징**: while 루프를 통해 API의 여러 페이지에 대해 순차적으로 호출하고 데이터를 저장합니다.
- **각 페이지별 검증**: 응답 데이터의 유효성을 매 반복마다 확인하여, 문제 발생 시 예외를 던져 전체 트랜잭션을 롤백합니다.
- **데이터 정합성 유지**: DB 저장 과정 전체에 `@Transactional`이 적용되어 중간에 문제가 발생하면 이전에 저장된 데이터도 롤백됩니다.
- **재시도 적용**: 네트워크나 API 문제로 인해 예외가 발생하면, `@Retryable`에 의해 전체 메소드가 최대 3회까지 재시도됩니다.

**동작 흐름 정리**

1. **API 호출**: OpenFeign 클라이언트를 통해 외부 API에 상품 데이터 요청을 보냅니다.
2. **응답 검증**: 응답 데이터의 유효성을 검사하여, 문제가 있을 경우 예외를 발생시킵니다.
3. **카테고리 조회 및 데이터 변환**: 내부 DB에서 필요한 카테고리를 조회한 후, 외부 API에서 받아온 데이터를 Product 엔티티로 변환합니다.
4. **DB 저장**: 변환된 상품 데이터를 DB에 한 번에 저장합니다.
5. **예외 발생 시 처리**: 네트워크 문제나 데이터 이상 등으로 인해 예외가 발생하면, `@Transactional`에 의해 전체 트랜잭션이 롤백되고 `@Retryable`에 의해 재시도가 이루어집니다.

이와 같이 외부 상품 데이터를 저장하는 로직은, 네트워크 오류나 데이터 이상 등 예외 상황에서도 재시도와 트랜잭션 롤백을 통해 데이터 정합성을 보장하도록 설계되어 있습니다.