# 3일차. **트랜잭션 전파 옵션**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 트랜잭션 관리와 데이터베이스 성능 최적화 방법을 다룹니다.

먼저, 트랜잭션 전파 옵션(REQUIRED, REQUIRES_NEW, NESTED, SUPPORTS 등)의 동작 방식을 이해하고, 이를 활용한 트랜잭션 분리와 예외 처리 방법을 실습합니다. 전파 옵션이 비즈니스
로직에 미치는 영향을 구체적으로 살펴보며 적합한 활용 방안을 익힙니다.

마지막으로, 트랜잭션 커밋과 롤백의 원리를 이해하고, 롤백 시 발생할 수 있는 문제점(외부 시스템과의 불일치, 대량 데이터 처리 시 관리의 복잡성)을 살펴봅니다.

</aside>

## **1. 트랜잭션 전파 이해**

**트랜잭션 전파**란 특정 메서드가 트랜잭션 범위 내에서 실행될 때, 이미 진행 중인 트랜잭션이 있는 경우 어떻게 동작할지를 정의하는 규칙입니다. 즉, **서비스 계층 등에서 하나의 메서드가 다른 메서드를 호출할
때, 트랜잭션 경계를 새로 설정할지 아니면 기존 트랜잭션에 참여할지를 결정하는 Spring의 핵심 기능입니다.** 이를 통해 복잡한 비즈니스 로직의 원자성을 보장하고 데이터 정합성을 관리할 수 있습니다.

### **1.1 핵심 전파 옵션 상세 분석**

**① `REQUIRED`**

현재 활성 상태의 트랜잭션이 있으면 해당 트랜잭션에 참여하고, 없으면 새로운 트랜잭션을 생성합니다.

- **세부 동작**:
    - **트랜잭션 존재 시**: 기존 트랜잭션의 범위에 포함되어 실행됩니다. 호출한 메서드와 동일한 물리 트랜잭션을 공유합니다.
    - **트랜잭션 부재 시**: 새로운 트랜잭션을 시작하고, 메서드 실행이 완료되면 해당 트랜잭션을 커밋하거나 롤백합니다.
- **핵심 사용 사례**:
    - 여러 개의 데이터 변경 작업이 하나의 논리적인 단위로 묶여야 할 때.
    - 가장 일반적인 서비스 계층의 메서드에 적용됩니다. (예: `주문 생성`, `사용자 정보 수정`)
- **주의 사항**:
    - 호출된 하위 메서드에서 예외가 발생하여 **롤백되면, 참여하고 있던 전체 물리 트랜잭션이 롤백**됩니다. 이로 인해 상위 메서드의 작업까지 모두 취소될 수 있습니다.
- **코드 예시**:

    ```java
    // ServiceA
    @Transactional // (propagation = Propagation.REQUIRED) 와 동일
    public void parentMethod() {
        // ... 로직 1 ...
        serviceB.childMethod(); // parentMethod의 트랜잭션에 참여
    }
    
    // ServiceB
    @Transactional(propagation = Propagation.REQUIRED)
    public void childMethod() {
        // ... 로직 2 ...
        // 여기서 예외 발생 시, 로직 1과 로직 2 모두 롤백됨
    }
    ```

**② `REQUIRES_NEW`**

항상 새로운 트랜잭션을 생성합니다. 이미 진행 중인 트랜잭션이 있다면, 그 트랜잭션을 일시 중단(suspend)하고 독립적인 새 트랜잭션을 시작합니다.

- **세부 동작**:
    - 호출한 쪽의 트랜잭션과 완전히 별개의 물리 트랜잭션에서 실행됩니다.
    - 자신의 트랜잭션은 호출한 쪽의 트랜잭션 상태(커밋/롤백)와 관계없이 **독립적으로 커밋되거나 롤백**됩니다.
- **핵심 사용 사례**:
    - 메인 로직의 성공 여부와 관계없이 반드시 처리되어야 하는 작업.
    - **로그 기록**, **이력(Audit) 저장** 등 메인 트랜잭션과 분리되어야 하는 부가 기능에 사용됩니다.
- **주의 사항**:
    - 새로운 커넥션을 획득하고 트랜잭션을 생성하므로 `REQUIRED`에 비해 성능 오버헤드가 발생할 수 있습니다.
- **코드 예시**:

    ```java
    // ServiceA
    @Transactional
    public void parentMethod() {
        // ... 주문 처리 로직 ...
        try {
            logService.logAction("주문 시도"); // 독립적인 새 트랜잭션으로 실행
        } catch (Exception e) {
            // 로그 기록 실패는 주문 처리에 영향을 주지 않음
        }
        // 주문 처리 중 예외가 발생해 parentMethod가 롤백되어도, logAction은 이미 커밋되었을 수 있음
    }
    
    // LogService
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAction(String message) {
        // ... 로그 DB에 메시지 저장 ...
        // 이 메서드는 자체적으로 커밋/롤백됨
    }
    ```

**③ `NESTED`**

진행 중인 트랜잭션이 있는 경우, 해당 트랜잭션 내에 중첩된 트랜잭션을 생성합니다. 진행 중인 트랜잭션이 없으면 `REQUIRED`와 동일하게 새 트랜잭션을 생성합니다.

- **세부 동작**:
    - 중첩 트랜잭션은 **별도의 커밋/롤백이 불가능**하며, 부모 트랜잭션의 커밋/롤백에 의존합니다.
    - 대신, 중첩 트랜잭션은 내부적으로 **Savepoint**를 사용합니다. 중첩 트랜잭션 범위 내에서 예외가 발생하면 해당 Savepoint까지만 롤백됩니다. 즉, **부분 롤백**이 가능합니다.
    - 부모 트랜잭션이 롤백되면, 자식 트랜잭션의 작업은 커밋되었더라도 모두 함께 롤백됩니다.
- **핵심 사용 사례**:
    - 하나의 큰 작업 단위 내에서 특정 로직만 실패 시 되돌리고 싶을 때.
    - 복잡한 업데이트 과정 중 일부 단계에서 오류가 발생해도 앞선 단계는 유지하고 싶을 경우.
- **주의 사항**:
    - 모든 `DataSource`가 Savepoint 기능을 지원하지는 않습니다. 사용 전 DB 호환성 확인이 필수입니다.
- **코드 예시**:

    ```java
    // ServiceA
    @Transactional
    public void parentMethod() {
        // ... 로직 1 (사용자 포인트 적립) ...
        try {
            serviceB.nestedMethod(); // 중첩 트랜잭션 시작 (Savepoint 생성)
        } catch(Exception e) {
            // nestedMethod만 롤백되고(Savepoint로 복귀), 로직 1은 유지됨
        }
        // parentMethod의 마지막에 전체 트랜잭션이 커밋됨
    }
    
    // ServiceB
    @Transactional(propagation = Propagation.NESTED)
    public void nestedMethod() {
        // ... 로직 2 (이벤트 쿠폰 발급) ...
        // 여기서 예외가 발생하면 로직 2만 롤백됨
    }
    ```

**④ `SUPPORTS`**

진행 중인 트랜잭션이 있으면 참여하고, 없으면 트랜잭션 없이 실행됩니다.

- **세부 동작**:
    - 호출한 쪽에 트랜잭션이 있으면 해당 트랜잭션에 참여하여 실행됩니다 (`REQUIRED`와 유사).
    - 호출한 쪽에 트랜잭션이 없으면, 트랜잭션 경계 없이 (non-transactional) 코드가 실행됩니다. 이 경우 커밋이나 롤백 개념이 적용되지 않습니다.
- **핵심 사용 사례**:
    - 데이터 변경이 없는 **단순 조회(Read-Only) 작업**에 적합합니다.
    - 트랜잭션이 필수적이지는 않지만, 다른 트랜잭션 작업에 포함될 때 함께 묶이면 좋은 경우에 사용됩니다.
- **주의 사항**:
    - 데이터의 정합성이 보장되어야 하는 **쓰기(Write) 작업에는 절대 사용해서는 안 됩니다.** 트랜잭션 없이 실행될 경우 데이터 불일치를 유발할 수 있습니다.
- **코드 예시**:

    ```java
    // ServiceA
    @Transactional
    public void parentMethod() {
        // ... 데이터 변경 로직 ...
        productService.getProductInfo(123L); // parentMethod의 트랜잭션에 참여하여 조회
    }
    
    // ProductService
    @Transactional(propagation = Propagation.SUPPORTS)
    public Product getProductInfo(Long id) {
        // ... 상품 정보 조회 로직 ...
        // 이 메서드가 트랜잭션 없이 단독으로 호출되어도 정상 동작함
    }
    ```

| 옵션             | 기존 트랜잭션 존재 시                  | 기존 트랜잭션 부재 시                       | 핵심 특징                       |
|----------------|-------------------------------|------------------------------------|-----------------------------|
| `REQUIRED`     | **참여** (동일한 물리 트랜잭션)          | **신규 생성**                          | 가장 일반적인 표준 옵션               |
| `REQUIRES_NEW` | **기존 트랜잭션 중단 후 신규 생성**        | **신규 생성**                          | 항상 독립적인 트랜잭션에서 실행           |
| `NESTED`       | **중첩 트랜잭션 생성** (Savepoint 활용) | **신규 생성** (`REQUIRED`와 동일)         | 부분 롤백 가능, 부모 트랜잭션에 종속적      |
| `SUPPORTS`     | **참여**                        | **트랜잭션 없이 실행** (Non-transactional) | 트랜잭션을 필수로 요구하지 않음, 주로 읽기 전용 |

### **1.2 전파 옵션의 전략적 활용 및 중요성**

**1. 메서드 간 트랜잭션 경계의 명확한 설정**

트랜잭션 전파 옵션은 '**어디까지를 하나의 작업 단위로 볼 것인가'**를 결정하는 핵심 도구입니다. 복잡한 서비스에서는 하나의 기능이 여러 내부 메서드 호출의 조합으로 이루어집니다.

- **하나의 트랜잭션으로 묶기 (`REQUIRED`)**: 예를 들어, 사용자가 '상품 주문'을 요청하면 시스템은 내부적으로 `① 주문 정보 생성`, `② 재고 수량 감소`, `③ 사용자 쿠폰 사용 처리`라는 세
  가지 메서드를 순차적으로 호출할 수 있습니다. 이 세 작업은 모두 성공해야만 주문이 완료된 것으로 간주할 수 있습니다. `REQUIRED` 옵션을 사용하면 이 모든 과정을 **하나의 물리적 트랜잭션**으로 묶어,
  중간에 하나라도 실패하면 모든 작업이 없었던 일처럼 **완전히 롤백**되도록 보장할 수 있습니다.
- **독립된 트랜잭션으로 분리 (`REQUIRES_NEW`)**: 반면, '주문' 트랜잭션 내에서 '실패 로그 기록' 메서드를 호출하는 경우를 생각해 봅시다. 주문 자체가 실패하더라도, "어떤 이유로 주문이
  실패했는지"에 대한 로그는 반드시 데이터베이스에 남아야 합니다. 이때 `REQUIRES_NEW`를 사용하면 **기존 주문 트랜잭션과 완전히 분리된 새로운 트랜잭션**을 생성하여, 주문의 성공 여부와 관계없이 로그
  기록을 안전하게 커밋할 수 있습니다.

**2. 정교한 예외 및 롤백 시나리오 관리**

전파 옵션은 예외 발생 시 **롤백의 영향 범위를 제어**하는 데 결정적인 역할을 합니다.

- **전체 롤백**: `REQUIRED`로 묶인 트랜잭션 그룹 내에서는 어느 메서드에서 예외가 발생하든 **전체 작업이 롤백**됩니다. 이는 데이터의 원자성을 보장하는 가장 기본적인 방법입니다.
- **부분 롤백 (`NESTED`)**: 예를 들어, '회원 가입' 시 '기본 정보 저장' 후 '추천인 포인트 지급'이라는 두 단계가 있다고 가정해 봅시다. 만약 추천인 ID가 잘못되어 포인트 지급에 실패하더라도,
  이미 저장된 회원의 기본 정보는 유지하고 싶을 수 있습니다. 이때 `NESTED` 옵션을 사용하면 포인트 지급 로직만 **부분적으로 롤백**(Savepoint를 통해)하고, 회원 가입 자체는 성공적으로 완료시킬
  수 있습니다.
- **독립적 롤백 (`REQUIRES_NEW`)**: `REQUIRES_NEW`로 실행된 메서드는 자신만의 트랜잭션 내에서만 롤백이 발생하며, **자신을 호출한 부모 트랜잭션에 어떠한 롤백 영향도 주지 않습니다.
  ** 이는 두 작업이 논리적으로 완전히 분리되어야 할 때 필수적입니다.

**3. 비즈니스 요구사항의 정확한 시스템 반영**

각 전파 옵션은 성능, 데이터 무결성, 시스템 안정성 등 다양한 비즈니스 요구사항을 충족시키기 위해 존재합니다.

- **데이터 무결성이 최우선인 경우**: 대부분의 데이터 생성, 수정, 삭제 작업에는 `REQUIRED`를 사용하여 원자성을 확보해야 합니다.
- **성능이 중요하고 트랜잭션이 불필요한 경우**: 데이터 변경 없이 단순히 정보를 조회하는 API나 통계 데이터를 계산하는 로직에는 `SUPPORTS`나 `NOT_SUPPORTED`를 사용하여 불필요한 트랜잭션
  오버헤드를 줄일 수 있습니다.
- **시스템 안정성이 중요한 경우**: 주요 로직과 분리되어야 하는 감사(audit) 로그나 모니터링 데이터 기록에는 `REQUIRES_NEW`를 사용하여 메인 서비스의 장애가 부가 기능에 영향을 미치거나, 그
  반대의 상황이 발생하는 것을 막아야 합니다.

### **1.3 사용 사례와 주의 사항**

**`REQUIRED`**

- **사용 사례**: 은행 계좌 이체 시, **A 계좌의 출금과 B 계좌의 입금**은 논리적으로 분리할 수 없는 하나의 작업입니다. 두 메서드 모두 `REQUIRED`로 설정하여 출금만 성공하고 입금이 실패하는
  치명적인 데이터 불일치 상황을 방지해야 합니다.
- **주의 사항**: 가장 편리하지만, 의도치 않게 너무 많은 메서드를 하나의 트랜잭션으로 묶게 되면 트랜잭션 유지 시간이 길어져 **데이터베이스 커넥션 점유 시간이 늘어나고 전체 시스템 성능에 악영향**을 줄 수
  있습니다.

**`REQUIRES_NEW`**

- **구체적 사용 사례**:
    - **로그 및 이력 기록**: `OrderService`의 `requestOrder()` 메서드가 구매를 처리하며 `LogService`의 `recordHistory()`를 호출해 "구매 시도" 이력을
      남기는 경우를 생각해 봅시다. 재고 부족 등의 예외로 `requestOrder()`의 메인 트랜잭션이 **롤백되더라도, "구매 시도" 이력은 반드시 DB에 남아야 합니다.** 이때
      `recordHistory()`에 `REQUIRES_NEW`를 적용하면, 구매 트랜잭션의 성공 여부와 관계없이 로그 기록 트랜잭션을 **독립적으로 커밋**할 수 있습니다.
- **주의 사항**: 새로운 트랜잭션을 생성하는 것은 **새로운 데이터베이스 커넥션을 획득**하는 것을 의미하므로, 빈번하게 호출될 경우 **성능 저하의 주된 원인**이 될 수 있습니다. 남용하지 않도록 주의해야
  합니다.

**`NESTED`**

- **사용 사례**:
    - **선택적 기능의 부분 롤백**: `PointService`의 `grantPoints()` 메서드가 기본 포인트를 지급한 후, 추가적으로 `CouponService`의
      `issueSpecialCoupon()`을 호출하여 특별 쿠폰을 지급하는 시나리오가 있습니다. 만약 쿠폰 발급 과정에서 오류가 발생하면, **쿠폰 발급만 취소하고 이미 지급된 기본 포인트는 그대로 유지**
      하고 싶을 때 `NESTED`가 적합합니다. `NESTED`는 Savepoint를 이용해 이러한 **부분 롤백**을 가능하게 하여, `REQUIRED`를 사용했을 때처럼 기본 포인트 지급까지 전체가
      롤백되는 상황을 막아줍니다.
- **주의 사항**: 모든 데이터베이스 관리 시스템(DBMS)이 `NESTED`가 사용하는 **Savepoint 기능을 지원하지는 않습니다.** 예를 들어, 일부 JPA 구현체나 특정 데이터베이스 드라이버에서는
  `NESTED` 옵션이 `REQUIRED`처럼 동작할 수 있으므로, 사용 전 반드시 **실행 환경의 지원 여부를 확인**해야 합니다.

**`SUPPORTS`**

- **사용 사례**: 상품 목록을 조회하는 메서드는 그 자체로는 트랜잭션이 필요 없지만, 다른 트랜잭션(예: 구매 처리) 내에서 호출될 경우, 해당 트랜잭션의 **일관된 데이터 뷰(Read Consistency)
  ** 내에서 실행되는 것이 유리할 수 있습니다. `SUPPORTS`는 이러한 유연함을 제공합니다.
- **주의 사항**: 이 옵션이 적용된 메서드는 트랜잭션 없이 실행될 수 있다는 점을 명심해야 합니다. 만약 개발 과정에서 해당 메서드에 **데이터를 변경하는 로직이 추가된다면, 데이터 정합성이 깨질 수 있는
  심각한 위험**이 있으므로 코드 리뷰 시 각별한 주의가 필요합니다.

---

## **2. 트랜잭션 전파 옵션 실습**

아래는 각 전파 옵션(Propagation Options)을 활용한 간단한 실습 예제입니다. 예제에서는 스프링의 `@Transactional` 어노테이션과 전파 옵션을 사용하여 부모 메서드와 자식 메서드 간의
트랜잭션 동작을 확인할 수 있도록 구성했습니다.

### 2.1 REQUIRED

`Propagation.REQUIRED` 옵션이 **비동기(`@Async`) 호출과 만났을 때** 트랜잭션이 어떻게 동작하는지 보여줍니다. 비동기 처리를 통해 사용자의 요청에 빠르게 응답하면서, 백그라운드에서는
데이터의 정합성을 보장하는 패턴입니다.

사용자가 구매 요청을 보내면, 시스템은 일단 요청을 **태스크 큐(Task Queue)**에 등록하고 사용자에게 즉시 응답합니다. 실제 구매 처리 로직은 별도의 스레드에서 비동기적으로 실행되어 데이터베이스에 구매
내역을 저장합니다.

**1. 구매 요청 접수 (OrderRequest)**

사용자의 초기 구매 요청을 받아 태스크 큐에 작업을 등록하는 진입점입니다.

```java

@Transactional(propagation = Propagation.REQUIRED)
public void orderRequest(OrderRequest request) {
    TaskQueue taskQueue = taskQueueService.requestQueue(TaskType.Order);
    orderProcess(taskQueue.getId(), request);
}
```

- **주요 역할**: 구매 요청을 받아 처리할 작업을 큐에 넣습니다.
- **트랜잭션 흐름**:
    - `Propagation.REQUIRED`: 이 메서드가 호출되는 시점에는 진행 중인 트랜잭션이 없으므로 **새로운 트랜잭션(Tx-A)이 시작**됩니다.
    - `orderProcess` 메서드는 `@Async`로 호출되므로, `OrderRequest`의 **트랜잭션(Tx-A)은** `orderProcess`**를 기다리지 않습니다.**
    - `requestQueue` 작업만 완료되면, **Tx-A는 즉시 커밋**되고 메서드는 종료됩니다.

**2. 비동기 구매 처리 (OrderProcess)**

별도의 스레드에서 실제 구매 로직을 수행합니다.

```java

@Async
@Transactional(propagation = Propagation.REQUIRED)
public void orderProcess(Long taskQueueId, OrderRequest request) {
    taskQueueService.processQueueById(taskQueueId, (taskQueue) -> {
        Order order = createAndSaveOrder(user);

        taskQueue.setEventId(order.getId());

        List<OrderProduct> orderProducts = createAndProcessOrderProducts(
                request.getProducts(), order);

        BigDecimal totalPrice = calculateTotalPrice(orderProducts);
        order.setTotalPrice(totalPrice);
    });
}
```

- **주요 역할**: 태스크 큐의 ID를 기반으로 실제 구매 데이터를 생성하고 저장합니다.
- **트랜잭션 흐름**:
    - `@Async`: 이 어노테이션 때문에 `orderRequest`를 호출한 스레드가 아닌 **별도의 새 스레드에서 실행**됩니다. 따라서 호출자의 트랜잭션(Tx-A)을 이어받지 않습니다.
    - `Propagation.REQUIRED`: 현재 스레드에 진행 중인 트랜잭션이 없으므로 **완전히 새로운 트랜잭션(Tx-B)을 시작**합니다.
    - 이 메서드 내의 모든 데이터베이스 작업(구매 저장, 총액 계산 등)은 **Tx-B** 내에서 실행됩니다.

**3. 태스크 큐 상태 관리 (processQueueById)**

비동기 작업의 진행 상태를 관리하고, 실제 비즈니스 로직을 실행합니다.

```java

@Transactional(propagation = Propagation.REQUIRED)
public void processQueueById(Long taskQueueId, Consumer<TaskQueue> task) {
    TaskQueue taskQueue = taskQueueRepository.findByIdForUpdate(taskQueueId)
            .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_TASK));

    updateStatus(taskQueue, TaskStatus.PROCESSING);

    task.accept(taskQueue);  // 여기서 orderProcess 내부 로직(람다) 수행

    updateStatus(taskQueue, TaskStatus.COMPLETED);
}
```

- **주요 역할**: `TaskQueue`의 상태를 '진행 중'으로 변경하고, 전달받은 작업을 수행한 뒤 '완료'로 변경합니다.
- **트랜잭션 흐름**:
    - `Propagation.REQUIRED`: 이 메서드는 `orderProcess` 내부에서 **동기적으로 호출**됩니다. 따라서 이미 진행 중인 **`orderProcess`의 트랜잭션(Tx-B)에 그대로
      참여**합니다.
    - `findByIdForUpdate`: **비관적 잠금(Pessimistic Lock)**을 사용하여 다른 트랜잭션이 동일한 `TaskQueue` 레코드를 수정하지 못하도록 막습니다. 이 잠금은 트랜잭션(
      Tx-B)이 커밋되거나 롤백될 때까지 유지됩니다.
    - `task.accept(taskQueue)`를 통해 실행되는 구매 생성 로직 또한 동일한 트랜잭션(Tx-B) 내에서 처리됩니다.

**전체 트랜잭션 흐름 요약**

1. **`orderRequest` 호출**: **트랜잭션 A**가 시작됩니다. `TaskQueue`에 요청을 등록한 후, **트랜잭션 A**는 커밋되고 즉시 종료됩니다.
2. **`orderProcess` 비동기 호출**: 새로운 스레드에서 **트랜잭션 B**가 시작됩니다.
3. **`processQueueById` 호출**: `orderProcess`와 같은 스레드에서 호출되므로, 기존 **트랜잭션 B**에 참여합니다.
4. **작업 수행**: `findByIdForUpdate`로 `TaskQueue` 레코드를 잠그고, 상태 변경 및 모든 구매 관련 데이터 처리가 **트랜잭션 B** 안에서 수행됩니다.
5. **작업 완료**: `orderProcess` 메서드가 성공적으로 종료되면, **트랜잭션 B**가 커밋되어 `TaskQueue`의 상태 변경과 구매 관련 데이터 변경이 모두 한 번에 데이터베이스에 반영됩니다.
   예외 발생 시 **트랜잭션 B** 전체가 롤백됩니다.

**예상되는 트랜잭션 동작**

| 메서드                  | 트랜잭션 전파    | 트랜잭션 상태                     | 트랜잭션 범위                              |
|----------------------|------------|-----------------------------|--------------------------------------|
| `orderRequest`       | `REQUIRED` | **새로운 트랜잭션 생성 (Tx-A)**      | `taskQueue` 등록 후 즉시 종료               |
| `orderProcess` (비동기) | `REQUIRED` | **새로운 트랜잭션 생성 (Tx-B)**      | `orderProcess` 메서드 전체가 트랜잭션 범위       |
| `processQueueById`   | `REQUIRED` | **`orderProcess` 트랜잭션에 참여** | `processQueueById` 내 모든 작업이 Tx-B에 포함 |

### 2.2 REQUIRES_NEW

`Propagation.REQUIRES_NEW` 옵션은 호출된 메서드가 **항상 자신만의 새로운 트랜잭션**을 시작하도록 강제합니다. 부모 트랜잭션이 존재하더라도 이를 잠시 보류(suspend)하고, 완전히 독립적인
트랜잭션 내에서 실행됩니다.

**비동기 구매 처리 (`orderProcess`)**

```java

@Async
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void orderProcess(Long taskQueueId, OrderRequest request) {
    taskQueueService.processQueueById(taskQueueId, (taskQueue) -> {
        Order order = save(request.getUserId());
        taskQueue.setEventId(order.getId());

        List<OrderItem> orderItems = orderProcessService.createOrderItems(request, order);

        BigDecimal totalPrice = orderProcessService.calculateTotalPrice(orderItems);
        order.setTotalPrice(totalPrice);
    });
}
```

**트랜잭션 흐름 분석**

1. **호출자 (`orderRequest`)**:
    - `orderRequest` 메서드가 자신의 트랜잭션(Tx-A)을 시작합니다.
    - `@Async`로 `orderProcess`를 호출하면, **호출자는 더 이상 기다리지 않고** 자신의 로직을 마친 후 트랜잭션(Tx-A)을 커밋/롤백합니다.
2. **비동기 메서드 (`orderProcess`)**:
    - `@Async`에 의해 새로운 스레드에서 실행됩니다.
    - `Propagation.REQUIRES_NEW` 옵션에 따라, 호출자의 트랜잭션(Tx-A) 존재 여부와 관계없이 **항상 새로운 트랜잭션(Tx-B)을 시작**합니다.
    - 이 메서드 내의 모든 데이터베이스 작업은 이 독립된 트랜잭션(Tx-B) 내에서 수행됩니다.
3. **내부 호출 (`processQueueById`)**:
    - `orderProcess` 내부에서 `processQueueById`가 호출되면, `propagation = REQUIRED` (기본값)이므로 **이미 진행 중인 `orderProcess`의 트랜잭션(
      Tx-B)에 참여**합니다.

**중요 개념: `@Async`와 `REQUIRES_NEW`**

이 예제처럼 `@Async`와 함께 사용하는 경우, `REQUIRED`와 `REQUIRES_NEW`의 **동작 결과는 사실상 동일**합니다. 왜냐하면 `@Async` 자체가 호출자와의 트랜잭션 연결을 끊고 새
스레드에서 시작하기 때문에, 새 스레드에는 어차피 기존 트랜잭션이 없기 때문입니다.

`REQUIRES_NEW`의 진정한 특징은 **동기(Synchronous) 호출**에서 나타납니다. 만약 `orderProcess`가 `@Async` 없이 부모 트랜잭션 내에서 호출되었다면,
`REQUIRES_NEW`는 부모 트랜잭션을 잠시 멈추고 자신만의 독립적인 트랜잭션을 생성하여 실행했을 것입니다.

**트랜잭션 동작 요약**

| 메서드                  | 트랜잭션 전파        | 트랜잭션 상태                     | 트랜잭션 범위                              |
|----------------------|----------------|-----------------------------|--------------------------------------|
| `orderRequest`       | `REQUIRED`     | **새로운 트랜잭션 생성 (Tx-A)**      | `orderRequest` 메서드 내에서만 유지           |
| `orderProcess` (비동기) | `REQUIRES_NEW` | **새로운 트랜잭션 생성 (Tx-B)**      | `orderProcess` 메서드 전체 범위             |
| `processQueueById`   | `REQUIRED`     | **`orderProcess` 트랜잭션에 참여** | `processQueueById` 내 모든 작업이 Tx-B에 포함 |

- **완벽한 트랜잭션 분리**: `orderRequest`의 트랜잭션(Tx-A)과 `orderProcess`의 트랜잭션(Tx-B)은 서로에게 아무런 영향을 주지 않습니다.
- **독립적인 예외 처리**: `orderProcess`에서 예외가 발생해 Tx-B가 롤백되더라도, 이미 커밋된 Tx-A에는 영향이 없습니다. 반대의 경우도 마찬가지입니다.

**시나리오별 동작 분석**

**✅ 정상 흐름**

1. `orderRequest`가 **Tx-A**를 시작하고, 태스크를 큐에 등록한 뒤 **Tx-A**를 커밋합니다.
2. 별도 스레드에서 `orderProcess`가 **Tx-B**를 시작합니다.
3. 모든 구매 처리 로직이 성공적으로 완료되면 **Tx-B**가 커밋됩니다. (Tx-A와 Tx-B는 완전히 별개로 커밋)

**❌ 예외 발생 흐름**

- **`orderRequest`에서 예외 발생 시**:
    - **Tx-A**는 롤백됩니다.
    - 하지만 `orderProcess`는 이미 호출이 예약되었거나 실행 중일 수 있으며, 정상적으로 **자신의 트랜잭션(Tx-B)을 계속 진행**합니다.
- **`orderProcess`에서 예외 발생 시**:
    - `orderProcess` 내부의 모든 작업이 포함된 **Tx-B만 롤백**됩니다.
    - 이미 커밋된 **Tx-A에는 아무런 영향을 주지 않습니다.**

### 2.3 NESTED

`Propagation.NESTED`는 기존 트랜잭션 안에서 **서브 트랜잭션(sub-transaction)**을 생성합니다. 이 서브 트랜잭션은 데이터베이스의 **SAVEPOINT**를 이용해 구현되며, 독립적으로
롤백될 수 있어 **부분적인 실패 처리**가 가능합니다. 하지만, 최종적으로는 부모 트랜잭션의 운명에 종속되어 부모가 롤백되면 함께 롤백됩니다.

`OrderService` **(부모 서비스)**

```java

@Service
@RequiredArgsConstructor
public class OrderService {

    private final TaskQueueService taskQueueService;
    private final OrderProcessService orderProcessService;
    private final OrderCancelService orderCancelService;
    private final UserRepository userRepository;

    // 최상위 트랜잭션 시작 (기본값: Propagation.REQUIRED)
    @Transactional
    public void orderRequest(OrderRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

        TaskQueue taskQueue = taskQueueService.requestQueue(TaskType.ORDER);
        orderProcessService.orderProcess(taskQueue.getId(), request, user);
    }
}
```

`OrderProcessService` **(자식 서비스)**

```java

@Service
@RequiredArgsConstructor
public class OrderProcessService {

    @Async
    @Transactional(propagation = Propagation.NESTED)
    public void orderProcess(Long taskQueueId, OrderRequest request, User user) {
        taskQueueService.processQueueById(taskQueueId, (taskQueue) -> {
            Order order = createAndSaveOrder(user);

            taskQueue.setEventId(order.getId());

            List<OrderProduct> orderProducts = createAndProcessOrderProducts(
                    request.getProducts(), order);

            BigDecimal totalPrice = calculateTotalPrice(orderProducts);
            order.setTotalPrice(totalPrice);
        });
    }
}
```

**트랜잭션 흐름 분석**

- `orderRequest` **메서드**: `Propagation.REQUIRED`에 의해 **최상위 트랜잭션(Tx-A)이 시작**됩니다.
- `orderProcess` **메서드 (동기 호출)**: 부모 트랜잭션(Tx-A)이 존재하는 상태에서 호출되므로, `Propagation.NESTED`에 의해 **서브 트랜잭션(Tx-B)이 생성**됩니다. 이
  시점에 DB에는 SAVEPOINT가 설정됩니다. 이 서브 트랜잭션은 독립적으로 롤백될 수 있습니다.
- **`processQueueById` 메서드**: `orderProcess` 내부에서 호출되며, `Propagation.REQUIRED`이므로 현재 진행 중인 **`orderProcess`의 서브 트랜잭션(
  Tx-B)에 참여**하게 됩니다.

**상세 시나리오별 흐름**

| 메서드                 | 트랜잭션 전파    | 트랜잭션 상태                        | 트랜잭션 범위                       |
|---------------------|------------|--------------------------------|-------------------------------|
| `orderRequest`      | `REQUIRED` | **최상위 트랜잭션 시작 (Tx-A)**         | 메서드 전체                        |
| `orderProcess` (동기) | `NESTED`   | **서브 트랜잭션 생성 (Tx-B)**          | `orderProcess` 메서드 전체         |
| `processQueueById`  | `REQUIRED` | **`orderProcess` 서브 트랜잭션에 참여** | `processQueueById` 내 모든 작업 포함 |

**1. ✅ 정상 흐름**

- `orderRequest`(Tx-A) 실행 → `orderProcess`(Tx-B) 실행 및 성공 → `processQueueById`의 남은 로직 실행 후 최종 커밋.
- **결과**: 모든 작업이 정상적으로 DB에 반영됩니다.

**2. ❌** `orderProcess`**에서 예외 발생 (자식 실패)**

- `orderRequest`(Tx-A) 실행 → `orderProcess`(Tx-B) 실행 중 예외 발생.
- `orderProcess`의 **서브 트랜잭션(Tx-B)만 SAVEPOINT 지점으로 롤백**됩니다.
- `orderRequest`의 `try-catch` 블록이 예외를 처리하므로, 부모 트랜잭션은 중단되지 않고 계속 진행되어 **최종 커밋**됩니다.
- **결과**: `orderProcess` 내 작업은 DB에 반영되지 않지만, `orderRequest`에서 수행한 작업(예: `taskQueueService.requestQueue`)은 성공적으로 커밋됩니다. (
  부분 롤백)

**3. ❌** `orderRequest`**에서 예외 발생 (부모 실패)**

- `orderRequest`(Tx-A) 실행 → `orderProcess`(Tx-B)는 성공적으로 실행 완료.
- 이후 `orderRequest`의 다른 로직에서 예외가 발생하여 **최상위 트랜잭션(Tx-A)이 롤백**됩니다.
- **결과**: 최상위 트랜잭션이 롤백되므로, 그 안에서 성공했던 **서브 트랜잭션(Tx-B)의 커밋 내용도 모두 함께 롤백**됩니다. DB에는 아무것도 반영되지 않습니다.

**NESTED의 장단점 및 활용 전략**

| 장점                                                | 단점                                                   |
|---------------------------------------------------|------------------------------------------------------|
| 서브 트랜잭션 단위로 커밋/롤백 가능 → **부분 실패를 우아하게 처리**할 수 있음.  | 최상위 트랜잭션이 롤백되면 서브 트랜잭션도 **무조건 롤백됨** (부분적으로 살릴 수 없음). |
| `REQUIRES_NEW`와 달리 DB 커넥션을 재사용하므로 **성능상 이점**이 있음. | 모든 데이터베이스가 **SAVEPOINT를 지원하는 것은 아님** (사용 전 확인 필수).   |

`Propagation.NESTED`는 **부분적으로 실패를 허용하면서도 최상위 트랜잭션에 대한 제어를 유지해야 할 때** 매우 적합합니다. `orderProcess`의 작업이 `orderRequest`와 강하게
결합되어 있으면서도, 자체적인 실패 시나리오를 독립적으로 처리해야 할 때 이상적인 선택입니다.

반대로, 최상위 트랜잭션의 성공/실패 여부와 **완전히 독립적인 트랜잭션이 필요하다면 `REQUIRES_NEW`**가 더 적합합니다.

### 2.4 SUPPORTS

`Propagation.SUPPORTS` 옵션은 **"트랜잭션이 있으면 참여하고, 없으면 그냥 실행한다"**는 유연한 규칙을 가집니다. 역할을 명확히 분리한 아래의 예제 코드를 통해 동작 방식을 확인해 보겠습니다.

```java

@Service
@RequiredArgsConstructor
public class OrderInfoService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    @Transactional(propagation = Propagation.SUPPORTS)
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_ORDER));
    }

}

```

```java

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderInfoService orderInfoService;
    private final OrderRepository orderRepository;

    // REQUIRED: 항상 트랜잭션을 보장
    @Transactional(propagation = Propagation.REQUIRED)
    public void orderRequest(OrderRequest request) {
        User user = orderInfoService.getUser(request.getUserId());

        TaskQueue taskQueue = taskQueueService.requestQueue(TaskType.ORDER);
        orderProcessService.orderProcess(taskQueue.getId(), request, user);
    }
}
```

**1. 트랜잭션 외부에서 직접 호출 시**

컨트롤러 등 트랜잭션이 없는 곳에서 `orderInfoService.getUser()`를 직접 호출하는 경우입니다.

- **실행 흐름**:
    1. `orderInfoService.getUser()`가 호출됩니다.
    2. `@Transactional(propagation = SUPPORTS)` 어노테이션이 동작합니다.
    3. 현재 활성화된 트랜잭션이 있는지 확인하지만, 없으므로 **새로운 트랜잭션을 생성하지 않고** 로직을 그대로 실행합니다.
    4. DB에서 사용자 정보를 조회하고 결과를 반환합니다.
- **결과**: 트랜잭션 관련 commit/rollback 오버헤드 없이 단순 조회 작업이 효율적으로 수행됩니다.

**전파 옵션 정리**

| 옵션                 | 핵심 동작                                 | 주 사용 사례                                              |
|--------------------|---------------------------------------|------------------------------------------------------|
| **`REQUIRED`**     | 있으면 참여, 없으면 **생성**.                   | **(기본값)** 데이터의 생성/수정/삭제 등 원자성이 보장되어야 하는 모든 일반적인 작업.  |
| **`REQUIRES_NEW`** | **항상 새로운** 트랜잭션을 생성.                  | 메인 로직의 성공/실패와 무관하게 반드시 기록되어야 하는 **로그, 이력, 알림** 등.    |
| **`NESTED`**       | 부모 트랜잭션 내에 **중첩 트랜잭션(SAVEPOINT) 생성**. | 하나의 큰 작업 내에서 **부분적인 실패를 롤백**하고 싶을 때. (예: 쿠폰 적용 실패)   |
| **`SUPPORTS`**     | 있으면 참여, 없으면 **트랜잭션 없이 실행**.           | 트랜잭션이 필수는 아니지만, 필요시 참여하면 좋은 **단순 조회(Read-Only)** 작업. |

---

## **3. 롤백과 커밋의 개념**

트랜잭션은 데이터베이스 작업을 하나의 논리적 단위로 처리하며, 작업의 성공 여부에 따라 데이터 변경 사항을 저장하거나 이전 상태로 복구합니다. 커밋(commit)은 작업이 성공적으로 완료된 경우 변경 사항을
영구적으로 저장하며, 롤백(rollback)은 오류 발생 시 모든 작업을 취소하고 작업 전 상태로 되돌립니다. 이를 통해 데이터의 정합성과 무결성을 유지할 수 있습니다.

### **3.1 트랜잭션 커밋의 원리**

1. **정상 종료**:
    - 트랜잭션 내의 모든 작업(예: 상품 재고 차감 등)이 성공적으로 완료되면 커밋을 통해 변경 사항이 영구적으로 저장됩니다.
    - **예시**: 판매 시, 상품의 재고(stock)를 차감한 후 정상적으로 트랜잭션이 커밋되면, 상품 정보(Product)의 재고 변경 내역이 데이터베이스에 반영됩니다.

        ```java
          @Transactional
          public void sellProduct(Long productId, int quantity) {
            // 상품 조회: 존재하지 않으면 예외 발생
            Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_PRODUCT));
        
            // 재고 차감: 엔티티 내 reduceStock 메서드를 활용
            product.reduceStock(quantity);
        
            // 변경 사항 저장: 트랜잭션 커밋 시점에 DB에 반영됨
            productRepository.save(product);
          }
        ```

2. **데이터 안정성 보장**:
    - 커밋된 데이터는 시스템 장애나 예기치 않은 상황에서도 안전하게 보존됩니다.
    - **예시**: 판매 트랜잭션이 정상 커밋된 경우, 시스템 장애가 발생하더라도 이미 업데이트된 상품의 재고 정보는 그대로 유지됩니다.

### **3.2 트랜잭션 롤백의 원리**

1. **오류 처리**:
    - 트랜잭션 내에서 오류가 발생하면, 해당 작업과 관련된 모든 변경 사항을 롤백하여 이전 상태로 복구합니다.
    - **예시**: 판매 과정 중, 재고가 부족한 상황에서 예외가 발생하면 재고 차감 작업 역시 롤백되어 상품의 재고가 원래 상태로 복원됩니다.

        ```java
          @Transactional
          public void sellProductWithError(Long productId, int quantity) {
            // 상품 조회
            Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_PRODUCT));
        
            // 재고 부족 체크: 재고가 부족하면 예외 발생하여 트랜잭션 롤백
            if (product.getStock() < quantity) {
              throw new ServiceException(ServiceExceptionCode.OUT_OF_STOCK_PRODUCT);
            }
        
            // 재고 차감
            product.reduceStock(quantity);
        
            // 변경 사항 저장: 예외가 없으면 커밋되어 DB에 반영됨
            productRepository.save(product);
          }
        ```

2. **데이터 정합성 유지**:
    - 작업 도중 발생한 오류로 인해 일부 변경 사항만 저장되는 것을 방지하여, 데이터의 일관성을 유지합니다.
    - **예시**: 재고 차감 작업 도중 예외가 발생하면, 이미 변경된 재고 정보는 롤백되어 상품 데이터의 정합성이 보장됩니다.

### **3.3 롤백 시 발생할 수 있는 문제점**

1. **데이터 정합성 문제 (외부 시스템과의 불일치)**:
    - 트랜잭션 외부에서 수행되는 작업(예: 외부 알림, 결제 연동 등)은 롤백 대상에 포함되지 않을 수 있어, DB와 외부 시스템 간 상태 불일치가 발생할 수 있습니다.
    - **예시**: 상품 판매 후 재고 차감과 동시에 외부 알림 서비스를 호출했을 때, 알림은 성공적으로 전송되었으나 DB 작업 중 예외가 발생하여 롤백되면, 외부 시스템에서는 재고 차감 알림을 받았지만
      DB에는 반영되지 않은 상태가 발생할 수 있습니다.

        ```java
          @Transactional
          public void sellProductAndNotify(Long productId, int quantity) {
            Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_PRODUCT));
        
            product.reduceStock(quantity);
        
            // 트랜잭션 외부에서 실행되는 외부 알림 서비스 호출
            notificationService.sendStockReductionNotification(product);
        
            // 이후 DB 저장 작업에서 예외 발생 시 전체 트랜잭션 롤백 (단, 알림은 이미 전송됨)
            productRepository.save(product);
          }
        ```

2. **복잡한 트랜잭션 관리**:
    - 대량 데이터를 처리하거나, 여러 작업이 반복적으로 수행되는 경우 일부 작업이 실패할 때 이미 커밋된 부분을 개별적으로 관리해야 하는 복잡성이 존재합니다.
    - **예시**: 여러 상품에 대해 일괄 판매를 처리할 때, 일부 상품의 재고 부족으로 예외가 발생하면, 이미 처리된 다른 상품들의 재고 변경 여부를 개별적으로 검토하고 관리해야 할 수 있습니다.

        ```java
        @Transactional
        public void processBulkSales(List<Sale> sales) {
            for (Sale sale : sales) {
                Product product = productRepository.findById(sale.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException("상품이 존재하지 않습니다."));
        
                // 재고 차감
                product.reduceStock(sale.getQuantity());
        
                // 특정 조건에서 예외 발생 시, 전체 트랜잭션이 롤백되어 모든 상품의 재고 변경이 취소됨
                if (sale.getQuantity() > product.getStock()) {
                    throw new RuntimeException("일부 상품의 재고 부족으로 처리 실패: " + product.getName());
                }
        
                productRepository.save(product);
            }
        }
        ```

트랜잭션의 커밋과 롤백은 **데이터 정합성과 무결성**을 유지하기 위한 핵심 메커니즘입니다.

- **커밋**은 모든 작업이 정상적으로 완료된 후 변경 사항을 영구적으로 저장하여, 시스템 장애 상황에서도 안전하게 데이터를 보존합니다.
- **롤백**은 오류 발생 시 모든 변경 사항을 취소하여, 데이터의 불완전하거나 잘못된 저장을 방지합니다.

특히, 외부 시스템과의 연동이나 대량 데이터 처리 시에는 추가적인 관리 전략(예: 보상 트랜잭션, 개별 처리 로직 등)이 필요함을 주의해야 합니다.

제공해주신 **Product 엔티티**의 `reduceStock()` 메서드와 함께 위 예시들을 참고하면, 트랜잭션 관리의 중요성과 발생 가능한 문제점들을 보다 쉽게 이해할 수 있습니다.
