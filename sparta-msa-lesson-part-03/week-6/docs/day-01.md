# 1일차. **트랜잭션 개념과 선언적/프로그래밍 방식 비교**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 트랜잭션의 개념과 핵심 원칙(ACID)을 이해하고, 선언적 트랜잭션(`@Transactional`)과 프로그래밍 방식(`TransactionManager`)을 활용한 트랜잭션 관리 방법을 배웁니다. 

두 방식의 차이와 장단점을 비교하며, 실무에서 상황에 따라 적합한 방식을 선택할 수 있는 기준을 익힙니다. 또한, 실습을 통해 두 가지 방식을 활용한 트랜잭션 구현을 직접 경험하며, 비즈니스 로직에 맞는 트랜잭션
설계 방법을 학습합니다.

</aside>

## **1. 트랜잭션 개념 이해**

### **1.1 트랜잭션이란 무엇인가?**

트랜잭션(Transaction)은 데이터베이스에서 여러 작업을 하나의 논리적 작업 단위로 묶어 처리하는 것입니다.

트랜잭션의 목적은 작업 도중 오류가 발생하더라도 데이터베이스의 무결성과 일관성을 보장하는 데 있습니다.

### **1.2 트랜잭션의 주요 기능**

**1. 트랜잭션 시작**

- 트랜잭션을 시작하여 작업 단위를 묶고 처리 준비를 합니다.
- 작업 단위 내 모든 작업은 트랜잭션이 끝날 때까지 하나의 논리적 단위로 처리됩니다.

```sql
-- 트랜잭션 시작 (데이터베이스에 따라 BEGIN이나 START TRANSACTION 사용)
BEGIN
    ;
-- 또는
    START TRANSACTION;
```

**2. 작업 수행**

- 트랜잭션 내에서 데이터베이스 작업(읽기, 쓰기, 업데이트 등)을 수행합니다.
- 모든 작업은 트랜잭션이 종료되기 전까지 확정되지 않습니다.

**예제: 상품 주문 시 재고(stock) 감소 작업**

```sql
-- 주문 시 특정 상품의 재고 감소
UPDATE product
SET stock = stock - 1
WHERE id = '1';

-- 예를 들어, 주문 내역을 기록하는 작업도 함께 수행할 수 있습니다.
INSERT INTO category (name)
VALUES ('카테고리 명');
```

**3. 커밋 또는 롤백**

- **커밋**: 작업이 성공적으로 완료되면 변경 사항을 영구적으로 저장합니다.
- **롤백**: 작업 중 오류가 발생하거나 예외 상황이 감지되면 모든 변경 사항을 취소합니다.

**예제 코드**

```sql
-- 모든 작업이 성공적으로 수행되었다면:
COMMIT;

-- 작업 중 오류가 발생한 경우, 아래와 같이 롤백하여 변경 사항을 취소합니다:
ROLLBACK;
```

### 1.3 JDBC 트랜젝션 코드

JDBC 트랜잭션 방식은 일반적으로 데이터베이스와의 작업이 여러 단계로 이루어질 때, 그 모든 단계를 하나의 단위로 처리하고 성공 여부에 따라 **커밋(Commit)** 또는 **롤백(Rollback)** 할 수
있도록 관리하는 방법입니다.

트랜잭션 처리는 주로 데이터의 일관성과 무결성을 보장하기 위해 사용되며, **DataSource를 직접 사용하여** 명시적으로 트랜잭션을 시작하고 커밋하거나 롤백하는 코드가 필요합니다.

**JDBC 트랜잭션의 핵심 단계**

1. **트랜잭션 시작:**
    - 데이터베이스 연결을 얻은 후, 해당 연결의 자동 커밋을 비활성화합니다.
    - `connection.setAutoCommit(false);`를 호출하여 자동 커밋을 비활성화하면 트랜잭션이 수동으로 관리됩니다.
2. **쿼리 실행:**
    - PreparedStatement 또는 Statement 객체를 사용하여 필요한 데이터베이스 작업(INSERT, UPDATE, DELETE 등)을 실행합니다.
3. **커밋 또는 롤백:**
    - 모든 작업이 정상적으로 완료되면 `connection.commit()`을 호출하여 트랜잭션을 커밋합니다.
    - 예외가 발생하거나 오류가 발생하면 `connection.rollback()`을 호출하여 모든 변경사항을 취소합니다.

**CategoryJdbcRepository**

```java

@Slf4j
@Component
@RequiredArgsConstructor
public class CategoryJdbcRepository {

    private final DataSource dataSource;

    public Category save(Category category) throws SQLException {
        String sql = "INSERT INTO category (name) VALUES (?);";

        Connection connection = null;
        PreparedStatement preparedStatement = null;
        try {
            connection = dataSource.getConnection();

            preparedStatement = connection.prepareStatement(sql);
            preparedStatement.setString(1, category.getName());
            preparedStatement.executeUpdate(); // 쿼리 실행

            return category;
        } catch (SQLException error) {
            log.error("insert : ", error);
            throw error;

        } finally {
            JdbcUtils.closeStatement(preparedStatement);
            JdbcUtils.closeConnection(connection);
        }
    }

    public Category findById(Connection connection, Long categoryId) throws SQLException {
        String sql = "SELECT * FROM category WHERE id = ?";
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = connection.prepareStatement(sql);
            pstmt.setLong(1, categoryId);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                return Category.builder()
                        .name(rs.getString("name"))
                        .build();

            } else {
                throw new NoSuchElementException("categoryId : " + categoryId);
            }
        } catch (SQLException error) {
            log.error("findById : ", error);
            throw error;

        } finally {
            JdbcUtils.closeResultSet(rs);
            JdbcUtils.closeStatement(pstmt);
        }
    }

    public void update(Connection connection, Long categoryId, String name) throws SQLException {
        String sql = "UPDATE category SET name=? WHERE id = ?";

        PreparedStatement pstmt = null;
        try {
            pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, name);
            pstmt.setLong(2, categoryId);
            pstmt.executeUpdate();

        } catch (SQLException error) {
            log.error("update : ", error);
            throw error;

        } finally {
            JdbcUtils.closeStatement(pstmt);
        }
    }
}

```

**CategoryJdbcService**

```java

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryJdbcService {

    private final DataSource dataSource;
    private final CategoryJdbcRepository categoryJdbcRepository;

    public void update(Long categoryId, String name) throws SQLException {
        Connection connection = dataSource.getConnection();

        try {
            connection.setAutoCommit(false);

            Category category = categoryJdbcRepository.findById(connection, categoryId);

            if (Objects.nonNull(category)) {
                categoryJdbcRepository.update(connection, categoryId, name);
            }

            connection.commit();

        } catch (Exception error) {
            connection.rollback();
            throw new IllegalStateException(error);

        } finally {
            release(connection);
        }

    }

    private void release(Connection connection) {
        if (connection != null) {
            try {
                connection.setAutoCommit(true);
                connection.close();
            } catch (Exception error) {
                log.error("release : ", error);
            }
        }
    }
}
```

**CategoryController**

```java

@RestController
@RequiredArgsConstructor
@RequestMapping("category")
public class CategoryController {

    private final CategoryJdbcService categoryJdbcService;

    @PutMapping("/{categoryId}")
    public ApiResponse<Void> update(@PathVariable Long categoryId,
                                    @Valid @RequestBody CategoryRequest request) throws SQLException {
        categoryJdbcService.update(categoryId, request.getName());
        return ApiResponse.ok();
    }
}
```

---

## **2. 트랜잭션 관리 방식**

### 2.1 프로그래밍 방식 트랜잭션

프로그래밍 방식 트랜잭션 관리는 Spring의 `PlatformTransactionManager`를 이용하여

트랜잭션 경계를 **명시적으로** 제어하는 방식입니다.

개발자는 코드 내에서 트랜잭션을 시작하고, 비즈니스 로직 수행 후 커밋하거나 예외 상황 발생 시 롤백하는 등의 작업을 직접 구현합니다.

**특징 및 장점**

- **세밀한 제어**:

  트랜잭션의 시작, 커밋, 롤백 시점을 코드로 직접 제어하므로, 복잡하거나 조건에 따른 트랜잭션 제어가 가능합니다.

- **유연한 처리**:

  비즈니스 로직 내에서 특정 조건에 따라 부분 롤백 또는 다른 커밋 정책을 구현할 수 있습니다.

- **디버깅 용이**:

  트랜잭션의 각 단계가 코드에 명시되어 있어, 트랜잭션 동작 흐름을 보다 명확하게 파악할 수 있습니다.

**단점**

- **코드 복잡도 증가**:

  트랜잭션 관련 로직이 비즈니스 코드와 섞여서, 코드가 다소 장황해질 수 있습니다.

- **중복 코드**:

  여러 서비스 메서드에 동일한 트랜잭션 관리 코드를 반복 작성해야 할 수 있습니다.

**실행 순서**

1. **트랜잭션 시작**

    ```java
    TransactionStatus status = transactionManager.getTransaction(new DefaultTransactionDefinition());
    ```

    - 트랜잭션이 시작되며, 기본 설정값(DefaultTransactionDefinition)을 기반으로 트랜잭션을 생성합니다.
2. **작업 수행**

    ```java
    product.reduceStock(quantity);
    productRepository.save(product);
    ```

    - 비즈니스 로직을 처리하며, 트랜잭션 내에서 데이터베이스 작업이 이루어집니다.
3. **커밋**

    ```java
    transactionManager.commit(status);
    ```

    - 모든 작업이 정상적으로 완료되면 트랜잭션을 확정하여 변경 사항을 영구적으로 반영합니다.
4. **롤백**

    ```java
    transactionManager.rollback(status);
    ```

    - 작업 중 예외가 발생하면 변경 사항을 모두 취소하고, 데이터베이스를 원래 상태로 복구합니다.

**프로그래밍 방식 트랜잭션 적용 예제**

**ProductService**

```java

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductTransactionService {

    private final PlatformTransactionManager transactionManager;
    private final ProductRepository productRepository;

    public void updateProductStock(Long productId, int quantity) {
        TransactionStatus status = transactionManager.getTransaction(
                new DefaultTransactionDefinition());

        try {
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            if (product.getStock() < quantity) {
                throw new IllegalArgumentException("Insufficient stock");
            }

            product.reduceStock(quantity);
            productRepository.save(product);

            log.info("isTransaction : {}", TransactionSynchronizationManager.isActualTransactionActive());

            transactionManager.commit(status);

        } catch (Exception ex) {
            transactionManager.rollback(status);
            throw ex;
        }
    }
```

1. **트랜잭션 시작**
    - `transactionManager.getTransaction(new DefaultTransactionDefinition())`를 호출하여 새 트랜잭션을 시작합니다.
    - `DefaultTransactionDefinition`은 기본 트랜잭션 속성을 제공하며, 필요시 격리 수준(isolation)이나 전파(propagation) 옵션을 설정할 수 있습니다.
2. **비즈니스 로직 수행**
    - ProductRepository를 이용해 상품을 조회합니다.
    - 재고가 감소할 수량보다 부족하면 `IllegalArgumentException`을 발생시켜 예외 처리 루틴으로 넘어갑니다.
    - 재고를 감소시키기 위해 Product 엔티티의 `reduceStock()` 메서드를 호출한 후, 변경 사항을 저장합니다.
3. **트랜잭션 커밋**
    - 모든 작업이 정상적으로 완료되면 `transactionManager.commit(status)`를 호출하여 데이터베이스에 변경 사항을 반영합니다.
    - 이때 JPA의 영속성 컨텍스트에 있는 변경 사항들이 flush되어 커밋됩니다.
4. **트랜잭션 롤백**
    - 비즈니스 로직 중 예외가 발생하면 catch 블록에서 `transactionManager.rollback(status)`를 호출하여 트랜잭션을 롤백합니다.
    - 롤백을 통해 해당 트랜잭션 내의 모든 변경 사항이 데이터베이스에 반영되지 않고 취소됩니다.

**ProductServiceTest**

```java

@SpringBootTest
class ProductTransactionServiceTest {

    @Autowired
    private ProductTransactionService productTransactionService;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void testUpdateProductStockSuccess() {
        // given
        Long productId = 1L;
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

        // when
        productTransactionService.updateProductStock(product.getId(), 3);

        // then
        Product resultProduct = productRepository.findById(productId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

        Assertions.assertEquals(product.getStock(), resultProduct.getStock() + 3);
    }
}
```

아래 테스트 코드는 프로그래밍 방식 트랜잭션 관리로 구현한 ProductService의 동작을 검증합니다.

**프로그래밍 방식 트랜잭션 정리**

프로그래밍 방식 트랜잭션 관리는 다음과 같은 경우에 유리합니다.

- **세밀한 제어가 필요한 경우**:

  복잡한 비즈니스 로직이나 특정 조건에 따라 트랜잭션의 경계를 유연하게 제어해야 할 때.

- **예외 처리 로직 구현**:

  일부 로직만 롤백하거나, 특정 예외 발생 시 다른 보상 로직을 추가로 구현할 때 유용합니다.

반면, 코드 내에 트랜잭션 관리 로직이 섞이게 되어 코드가 복잡해질 수 있으므로,

비교적 단순한 트랜잭션 처리에는 선언적 방식(`@Transactional`)을 고려하는 것도 좋습니다.

이 예제를 통해 개발자는 Spring의 `PlatformTransactionManager`를 활용한 프로그래밍 방식 트랜잭션 관리의 원리와 구현 방법, 그리고

예외 발생 시 롤백 처리까지 직접 제어하는 방법을 자세히 이해할 수 있습니다.

### 2.2 선언적 트랜잭션

- **자동 경계 처리**:

  `@Transactional` 어노테이션을 이용하면, Spring이 AOP 프록시를 통해 해당 메서드의 실행 전후에 트랜잭션을 자동으로 시작, 커밋, 롤백합니다. 개발자는 직접 `commit`이나
  `rollback`을 호출할 필요가 없습니다.

- **간결한 코드**:

  트랜잭션 관리 코드를 비즈니스 로직에서 분리할 수 있으므로 코드가 훨씬 간결해집니다. 즉, 핵심 비즈니스 로직에 집중할 수 있습니다.

- **세밀한 제어 옵션**:

  `@Transactional` 어노테이션은 여러 속성을 지원합니

    - **propagation**: 트랜잭션 전파 규칙을 설정합니다. (예: REQUIRED, REQUIRES_NEW 등)
    - **isolation**: 트랜잭션 격리 수준을 설정합니다.
    - **readOnly**: 읽기 전용 트랜잭션으로 최적화할 수 있습니다.
    - **rollbackFor**: 롤백 대상으로 처리할 예외를 지정할 수 있습니다.
- **예외 처리와 롤백**:

  기본적으로 `RuntimeException`이나 `Error`가 발생하면 자동으로 롤백되며, 체크 예외에 대해서는 별도의 설정(예: `rollbackFor` 속성)이 필요합니다.

**선언적 트랜잭션 적용 예제**

아래는 `@Transactional` 어노테이션을 사용하여 Product 엔티티의 재고를 업데이트하는 서비스를 구현한 예제입니다.

ProductService.java

```java

@Transactional(readOnly = true)
public Product getProduct(Long productId) {
    return productRepository.findById(productId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));
}

@Transactional
public void updateProductStockTransactional(Long productId, int quantity) {
    Product product = productRepository.findById(productId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    if (product.getStock() < quantity) {
        throw new DomainException(DomainExceptionCode.OUT_OF_STOCK_PRODUCT);
    }

    product.reduceStock(quantity);

    log.info("isTransaction : {}", TransactionSynchronizationManager.isActualTransactionActive());
}
```

- **클래스 레벨 @Transactional**:

  클래스에 어노테이션을 선언하면 해당 클래스의 모든 public 메서드에 트랜잭션이 적용됩니다. 읽기 전용 작업은 메서드 단위로 `@Transactional(readOnly = true)`를 지정할 수 있습니다.

- **트랜잭션 경계**:

  메서드 실행 전 Spring AOP가 트랜잭션을 시작하고, 메서드 실행이 정상적으로 종료되면 커밋합니다. 예외가 발생하면 자동으로 롤백 처리됩니다.

- **예외와 롤백**:

  재고 부족 상황에서 **ServiceException**을 발생시키면, 해당 예외는 기본적으로 unchecked 예외이므로 트랜잭션이 자동으로 롤백됩니다.

- **자동 flush**:

  트랜잭션 커밋 시점에 영속성 컨텍스트에 있는 변경 내용이 자동으로 데이터베이스에 반영됩니다.

**ProductServiceDeclarativeTest.java**

```java

@Test
void testUpdateProductStockSuccessTransactional() {
    // given
    Long productId = 1L;
    Product product = productTransactionService.getProduct(productId);

    // when
    productTransactionService.updateProductStockTransactional(product.getId(), 3);

    // then
    Product resultProduct = productRepository.findById(productId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    Assertions.assertEquals(product.getStock(), resultProduct.getStock() + 3);
}
```

**선언적 트랜잭션 관리의 장단점**

- **장점**
    - **코드 간결성**: 트랜잭션 경계를 직접 제어할 필요 없이 어노테이션 한 줄로 처리할 수 있습니다.
    - **비즈니스 로직과 분리**: 트랜잭션 관련 코드를 분리하여 핵심 로직에 집중할 수 있습니다.
    - **유연한 설정**: 다양한 속성(전파, 격리 수준, 롤백 대상 등)을 어노테이션으로 쉽게 설정할 수 있습니다.
- **단점**
    - **AOP의 제약**: 선언적 트랜잭션은 Spring AOP를 기반으로 하므로, private 메서드나 self-invocation(자기 호출)에는 적용되지 않습니다.
    - **숨겨진 로직**: 트랜잭션 경계가 코드에 명시적으로 드러나지 않아, 내부 동작을 파악하기 어려울 수 있습니다.

이처럼 선언적 트랜잭션 관리는 코드의 간결함과 유지보수성을 높여주며, Spring의 AOP 기반 지원 덕분에 복잡한 트랜잭션 경계를 손쉽게 관리할 수 있습니다. 비즈니스 로직은 순수하게 구현하고, 트랜잭션 경계와
예외 처리 정책은 어노테이션 설정을 통해 중앙집중적으로 관리할 수 있다는 점이 큰 장점입니다.

### **2.3 선언적 트랜잭션과 프로그래밍 방식 비교**

| **항목**     | **선언적 트랜잭션**      | **프로그래밍 방식**           |
|------------|-------------------|------------------------|
| **코드 간결성** | 어노테이션을 사용해 간단히 설정 | 직접 작성해야 하므로 복잡할 수 있음   |
| **유지보수**   | 트랜잭션 로직이 코드와 분리됨  | 트랜잭션 로직과 비즈니스 로직 혼합 가능 |
| **유연성**    | 전역 설정으로 동작 제어 가능  | 세부적인 제어 및 조건 처리 가능     |
| **적용 사례**  | 일반적인 트랜잭션 관리에 적합  | 복잡한 트랜잭션 로직 구현에 적합     |

- **선언적 트랜잭션**은 간결하고 유지보수가 쉬우며, 단순한 트랜잭션 관리에 적합합니다.
- **프로그래밍 방식**은 복잡한 트랜잭션 로직을 구현할 때 유리하며, 세부 제어가 가능합니다.
- 실제 비즈니스 요구사항에 따라 두 방식의 장단점을 고려하여 적절히 선택하는 것이 중요합니다.