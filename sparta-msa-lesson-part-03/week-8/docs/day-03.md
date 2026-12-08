# 3일차. **단위 테스트와 API 테스트 작성 연습**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 코드의 안정성을 보장하는 두 가지 핵심 활동인 **단위 테스트(Unit Test)**와 **API 테스트** 작성법을 심도 있게 학습합니다. 먼저 단위 테스트의 개념과 이점을 이해하고, **JUnit**을 기반으로 **AAA(Arrange-Act-Assert)와 GWT(Given-When-Then)**라는 두 가지 핵심 패턴을 통해 좋은 테스트를 구조화하는 방법을 익힙니다.

이어서, 테스트 대상의 의존성을 제어하는 **Mockito**의 사용법을 배우고, **가짜 객체(Mock)**를 활용하여 외부 환경과 분리된 순수한 단위 테스트를 작성하는 방법을 실습합니다. 또한 명확한 **테스트 네이밍 규칙**과 **경계값 및 예외 상황을 다루는 방법**을 학습합니다.

다음으로, 단위 테스트로 검증한 작은 조각들이 모여 만들어진 기능을 **API 테스트**로 검증합니다. GUI 도구인 **Postman**을 활용해 수동으로 API를 테스트하는 방법부터 시작하여, **MockMvc**로 API 테스트를 자동화하는 방법을 익힙니다.
최종적으로는 이 모든 지식을 종합하여 **핵심 도메인 로직**과 **회원가입, 상품 삭제** 등 실제 API의 **성공 및 실패 시나리오**를 검증하는 종합 실습을 진행합니다.

</aside>

## 1. 단위 테스트(Unit Test): 내 코드의 가장 작은 조각 검증하기 🧩

테스트는 코드의 품질과 안정성을 보장하는 가장 중요한 활동입니다. 그중에서도 **단위 테스트**는 모든 테스트의 기초가 되는, 가장 작고 빠른 검증 단위입니다.

### 단위 테스트란 무엇인가?

- **단위 테스트(Unit Test)**란, 애플리케이션을 구성하는 가장 작은 단위(주로 **메서드 또는 클래스**)가 의도한 대로 정확히 동작하는지를 독립적으로 검증하는 테스트입니다.
- **핵심 원칙: "고립(Isolation)"**
    - 진정한 단위 테스트는 다른 컴포넌트나 외부 시스템(데이터베이스, 네트워크 등)에 **의존하지 않고** 오직 테스트 대상 코드만 고립시켜 검증해야 합니다.
    - 외부 의존성은 '**가짜 객체(Mock Object)'**를 사용하여 대체합니다. 예를 들어, `UserRepository`에 의존하는 `UserService`를 테스트할 때, 실제 DB에 연결하는
      대신 "이런 요청이 오면 이런 데이터를 주는 척해줘"라고 프로그래밍된 가짜 `UserRepository`를 사용합니다.

<aside>
💡

자동차 엔진을 개발한다고 상상해 보세요.

- **단위 테스트**: 엔진의 '점화 플러그' 부품 하나를 실험실의 테스트 장비에 연결하여, 정확한 전압에서 스파크가 잘 튀는지 **부품 하나만** 정밀 검사하는 것과 같습니다. (테스트 장비 = Mock 객체)
- **통합 테스트**: 점화 플러그, 피스톤, 밸브 등 모든 부품을 조립하여 '엔진'을 만든 뒤, 시동을 걸어보고 잘 돌아가는지 **조립품 전체**를 테스트하는 것과 같습니다.

</aside>

### 단위 테스트의 이점

1. **버그 조기 발견**: 개발 과정에서 버그를 가장 빠르게 발견할 수 있습니다. 작은 단위로 검증하기 때문에 문제의 원인을 즉시 파악하고 수정할 수 있어 디버깅 비용이 크게 줄어듭니다.
2. **자신감 있는 리팩토링**: 잘 작성된 단위 테스트 스위트는 코드의 동작을 보증하는 '안전망' 역할을 합니다. 내부 구조를 개선하는 리팩토링을 하더라도, 테스트가 통과한다면 기존 기능이 깨지지 않았다는
   자신감을 가질 수 있습니다.
3. **살아있는 문서 역할**: `test_whenUserIsVip_thenApply10PercentDiscount()` 와 같은 테스트 케이스는 그 자체로 "VIP 유저에게는 10% 할인이 적용되어야 한다"는
   비즈니스 요구사항을 명확하게 보여주는 살아있는 문서가 됩니다.

### 단위 테스트 vs. 통합 테스트: 무엇이 다른가?

| **구분**     | **단위 테스트 (Unit Test)**    | **통합 테스트 (Integration Test)**  |
|------------|---------------------------|--------------------------------|
| **테스트 범위** | 개별 클래스, 메서드 (작은 조각)       | 여러 모듈 간의 상호작용 (조립품)            |
| **의존성**    | 외부 시스템 의존 X (**Mock** 사용) | 데이터베이스, 외부 API 등 **실제 의존성 포함** |
| **실행 속도**  | **빠름**                    | 상대적으로 **느림**                   |
| **목적**     | 특정 기능의 **논리적 정확성** 검증     | 모듈 간 **데이터 흐름과 연동** 검증         |

---

## 2. JUnit 단위 테스트: 좋은 테스트를 작성하는 두 가지 패턴 📝

단순히 동작을 확인하는 것을 넘어, 누가 읽어도 **테스트의 의도를 명확히 파악**할 수 있고, **유지보수하기 좋은 테스트**를 작성하는 것은 매우 중요합니다. AAA와 GWT는 테스트 코드에 '구조'를 부여하여
이러한 목표를 달성하게 도와주는 검증된 패턴입니다.

### JUnit 테스트의 기본 구조

**1. 테스트 클래스와 `@Test` 어노테이션**

JUnit으로 테스트를 작성하려면, 먼저 테스트 코드를 담을 클래스를 생성합니다. 그리고 JUnit에게 어떤 메서드를 테스트로 실행해야 할지 알려주기 위해, 각 테스트 메서드 위에 **`@Test`** 어노테이션을
붙여야 합니다.

- **`@Test`**: 이 어노테이션이 붙은 메서드는 JUnit이 실행해야 할 독립적인 테스트 케이스임을 나타냅니다.

**2. 테스트 메서드 네이밍 규칙**

테스트 메서드의 이름은 그 자체로 **하나의 요구사항 명세서** 역할을 해야 합니다. '어떤 조건에서, 무엇을 테스트하며, 어떤 결과를 기대하는지'가 이름에 명확히 드러나는 것이 좋습니다.

- **좋은 네이밍 컨벤션 예시**:
    - `메서드명_should_기대행위_when_조건`
        - `calculateTotalPrice_should_returnSum_when_givenTwoItems`
    - `given_전제조건_when_행위_then_기대결과` (GWT 패턴과 일치)
        - `givenValidPrice_whenCalculateDiscount_thenCorrectValueIsReturned`

### Arrange-Act-Assert (AAA) 패턴: "준비, 실행, 검증"

AAA 패턴은 테스트를 **준비(Arrange), 실행(Act), 검증(Assert)**이라는 3개의 논리적인 단계로 명확하게 구분하여 작성하는 방식입니다. 절차적이고 직관적이어서 개발자들에게 매우 인기가 많습니다.

- **각 단계의 역할**
    - **`Arrange` (준비)**: 테스트에 필요한 모든 객체와 데이터를 준비하고 설정하는 단계입니다. 테스트 대상 객체, Mock 객체, 입력값 등을 모두 여기서 만듭니다.
    - **`Act` (실행)**: 준비된 데이터를 가지고, 테스트하고자 하는 **핵심 메서드를 단 한 번 호출**하는 단계입니다.
    - **`Assert` (검증)**: `Act` 단계의 실행 결과가 우리가 **기대하는 값과 일치하는지** 확인하는 단계입니다. `assertEquals`, `assertTrue` 등의 검증 메서드를
      사용합니다.

- **코드 예제: 할인 금액 계산 테스트**

    ```java
      @Test
      @DisplayName("재고가 충분한 상품을 주문하면 재고가 감소하고 구매가 성공한다")
      void process_should_decreaseStockAndSucceed_when_productInStock_aaa() {
        // Arrange
        OrderProductRequest orderItem = new OrderProductRequest();
        ReflectionTestUtils.setField(orderItem, "productId", 1L);
        ReflectionTestUtils.setField(orderItem, "quantity", 2);
    
        List<OrderProductRequest> orderItems = List.of(orderItem);
    
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(orderProductRepository.saveAll(anyList())).thenReturn(Collections.emptyList());
    
        // Act
        Order result = orderProcessService.process(testUser, orderItems);
    
        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getTotalPrice()).isEqualTo(new BigDecimal("2000000")); // 1,000,000 * 2
        assertThat(testProduct.getStock()).isEqualTo(8); // 10 - 2
    
        verify(productRepository).findById(1L);
        verify(orderRepository).save(any(Order.class));
        verify(orderProductRepository).saveAll(anyList());
      }
    ```

### Given-When-Then (GWT) 패턴: "스토리텔링 테스트"

GWT 패턴은 **행위 주도 개발(BDD)**에서 유래했으며, 테스트 코드를 마치 하나의 **'시나리오'나 '이야기'**처럼 자연스럽게 읽히도록 작성하는 방식입니다.

- **각 단계의 역할**
    - **`Given` (주어진 상황)**: 테스트가 진행될 전제 조건과 환경을 설정합니다. "이러한 상황이 주어졌을 때"를 의미하며, `Arrange` 단계와 역할이 같습니다.
    - **`When` (어떤 행동을 하면)**: 테스트할 실제 동작을 실행합니다. "사용자가 어떤 행동을 하면"을 의미하며, `Act` 단계와 역할이 같습니다.
    - **`Then` (이런 결과가 나와야 한다)**: 행동의 결과를 검증합니다. "이런 결과가 보장되어야 한다"를 의미하며, `Assert` 단계와 역할이 같습니다.

- **코드 예제: 구매 생성 시 재고 감소 테스트**

    ```java
      @Test
      @DisplayName("재고가 충분한 상품을 주문하면 재고가 감소하고 구매가 성공한다")
      void process_should_decreaseStockAndSucceed_when_productInStock_gwt() {
        // Given
        OrderProductRequest orderItem = new OrderProductRequest();
        ReflectionTestUtils.setField(orderItem, "productId", 1L);
        ReflectionTestUtils.setField(orderItem, "quantity", 2);
    
        List<OrderProductRequest> orderItems = List.of(orderItem);
    
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(orderProductRepository.saveAll(anyList())).thenReturn(Collections.emptyList());
    
        // When
        Order result = orderProcessService.process(testUser, orderItems);
    
        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotalPrice()).isEqualTo(new BigDecimal("2000000")); // 1,000,000 * 2
        assertThat(testProduct.getStock()).isEqualTo(8); // 10 - 2
    
        verify(productRepository).findById(1L);
        verify(orderRepository).save(any(Order.class));
        verify(orderProductRepository).saveAll(anyList());
      }
    ```

    - GWT 패턴에서는 종종 테스트 메서드 이름 자체도 `given...when...then...` 형식으로 지어 가독성을 극대화합니다.

### AAA vs. GWT: 언제 무엇을 쓸까?

| **항목**       | **Arrange-Act-Assert (AAA)** | **Given-When-Then (GWT)** |
|--------------|------------------------------|---------------------------|
| **표현 방식**    | 절차 중심 (개발자 친화적)              | 시나리오 중심 (이야기 형식)          |
| **가독성**      | 명확하고 직관적                     | 매우 높고, 비개발자도 이해 용이        |
| **주요 사용 사례** | **단순한 기능/메서드**의 입출력 값 검증     | **복잡한 비즈니스 규칙**이나 행위 검증   |
| **문서화 효과**   | 코드 중심적                       | 테스트 자체가 하나의 요구사항 명세서 역할   |

어떤 패턴이 절대적으로 우월한 것은 아닙니다.

- **단순한 계산이나 유틸리티성 메서드**를 테스트할 때는 간결한 **AAA 패턴**이 더 적합할 수 있습니다.
- **복잡한 비즈니스 시나리오**를 검증하거나, 테스트 코드를 통해 요구사항을 명확히 전달하고 싶을 때는 **GWT 패턴**이 매우 효과적입니다.

중요한 것은 두 패턴 모두 **테스트를 체계적으로 구조화**하여 **누구나 쉽게 이해하고 유지보수할 수 있도록 만든다**는 공통의 목표를 가진다는 점입니다.

---

## 3. Mockito로 단위 테스트하기: 가짜 객체로 의존성 제어하기 🎭

단위 테스트의 핵심은 **'고립(Isolation)'**입니다. 즉, 테스트 대상 코드를 다른 의존성으로부터 완벽하게 분리하여 오직 해당 코드의 로직만을 검증해야 합니다. 하지만 대부분의 서비스 객체는 다른
Repository나 Service에 의존하고 있습니다. 이때 **Mockito**는 '가짜 객체(Mock Object)'를 만들어 실제 의존성을 대체함으로써 완벽한 고립 테스트를 가능하게 해줍니다.

### Mockito 테스트 환경 설정

**1 의존성 추가**

Spring Boot의 `spring-boot-starter-test` 의존성은 기본적으로 **`mockito-core`** 라이브러리를 포함하고 있습니다. 여기에 JUnit 5와의 완전한 통합을 위해 **
`mockito-junit-jupiter`**를 추가해주는 것이 좋습니다.

- **`build.gradle`**

    ```java
    dependencies {
        // spring-boot-starter-test가 mockito-core를 포함
        testImplementation 'org.springframework.boot:spring-boot-starter-test' 
    
        // JUnit 5와 Mockito를 통합해주는 라이브러리 (권장)
        testImplementation 'org.mockito:mockito-junit-jupiter:5.12.0'
        mockitoAgent 'org.mockito:mockito-core:5.20.0@jar'
    }
    ```

**2 테스트 클래스 기본 설정: 어노테이션 활용**

Mockito를 더 깔끔하게 사용하기 위해, 테스트 클래스에 아래 어노테이션들을 활용합니다.

```java
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderProcessServiceTest {

    @InjectMocks
    private OrderProcessService orderProcessService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderProductRepository orderProductRepository;

    // ... 테스트 메서드 작성
}
```

- **`@ExtendWith(MockitoExtension.class)`**: JUnit 5에게 Mockito 관련 기능을 사용하겠다고 알려줍니다.
- **`@Mock`**: 해당 필드를 가짜(Mock) 객체로 만듭니다. 더 이상 `mock(RefundRepository.class)` 코드를 쓸 필요가 없습니다.
- **`@InjectMocks`**: `@Mock` 어노테이션이 붙은 객체들을 감지하여, 테스트 대상 객체(`refundService`)에 자동으로 주입해줍니다.

### Mock 객체와 Stubbing: 역할 구분하기

- **Mock 객체 (가짜 배우)**: 실제 객체의 껍데기만 가진 '가짜 객체' 또는 '대리 배우'입니다. 실제 로직은 없지만, 우리가 시키는 대로 행동할 수 있습니다.
  `mock(RefundRepository.class)` 코드를 통해 생성합니다.
- **Stubbing (대본 써주기)**: Mock 객체에게 특정 메서드가 호출될 때 어떻게 행동해야 할지 **미리 정해주는 행위**를 '스텁(Stub)' 또는 '스터빙(Stubbing)'이라고 합니다. 즉, 가짜
  배우에게 "이런 대사가 들리면, 이렇게 대답해"라고 대본을 써주는 것과 같습니다. `when(...).thenReturn(...)` 구문을 사용합니다.

### Mockito 기본 사용법: `given-when-then`과 함께하기

Mockito 테스트는 `given-when-then` (또는 AAA) 패턴과 매우 잘 어울립니다.

1. **`given` (준비)**: 테스트에 필요한 Mock 객체들을 생성하고, `when(...).thenReturn(...)`을 통해 이들의 행동(Stub)을 미리 정의합니다.
2. **`when` (실행)**: 테스트할 실제 메서드를 호출합니다.
3. **`then` (검증)**: 결과를 단정문(`Assertions`)으로 검증하거나, Mock 객체의 특정 메서드가 **예상대로 호출되었는지 `verify()`를 통해 확인**합니다.

### 실습: `OrderProcessService` 단위 테스트 작성하기

`OrderProcessService`는 `OrderRepository`(DB 저장)에 의존하고 있습니다. 우리는 필요한 의존성을 Mock 객체로 만들어 `OrderProcessService`의 로직만을 고립시켜
테스트할 것입니다.

- **테스트 대상 클래스 구조**

    ```java
    @Service
    @RequiredArgsConstructor
    public class OrderProcessService {
    
      private final OrderRepository orderRepository;
      private final ProductRepository productRepository;
      private final OrderProductRepository orderProductRepository;
      private final UserRepository userRepository;
    
      @Transactional
      public Order process(User user, List<OrderProductRequest> orderItems) {
        // 이제 order 메서드는 "무엇을 하는지" 명확히 보여준다.
        Order order = createAndSaveOrder(user);
        List<OrderProduct> orderProducts = createAndProcessOrderProducts(orderItems,
            order);
        BigDecimal totalPrice = calculateTotalPrice(orderProducts);
    
        order.setTotalPrice(totalPrice);
        return order;
      }
      
    //...  
    
    }
    ```

- 테스트 케이스 초기 설정

    ```java
    import static org.assertj.core.api.Assertions.assertThat;
    import static org.junit.jupiter.api.Assertions.assertThrows;
    import static org.mockito.ArgumentMatchers.any;
    import static org.mockito.ArgumentMatchers.anyList;
    import static org.mockito.ArgumentMatchers.anyLong;
    import static org.mockito.Mockito.never;
    import static org.mockito.Mockito.times;
    import static org.mockito.Mockito.verify;
    import static org.mockito.Mockito.when;
    
    import com.sparta.bootcamp.java_2_example.common.enums.OrderStatus;
    import com.sparta.bootcamp.java_2_example.common.exception.ServiceException;
    import com.sparta.bootcamp.java_2_example.domain.product.entity.Product;
    import com.sparta.bootcamp.java_2_example.domain.product.repository.ProductRepository;
    import com.sparta.bootcamp.java_2_example.domain.Order.dto.OrderProductRequest;
    import com.sparta.bootcamp.java_2_example.domain.Order.entity.Order;
    import com.sparta.bootcamp.java_2_example.domain.Order.repository.OrderProductRepository;
    import com.sparta.bootcamp.java_2_example.domain.Order.repository.OrderRepository;
    import com.sparta.bootcamp.java_2_example.domain.user.entity.User;
    import java.math.BigDecimal;
    import java.util.Collections;
    import java.util.List;
    import java.util.NoSuchElementException;
    import java.util.Optional;
    import org.junit.jupiter.api.BeforeEach;
    import org.junit.jupiter.api.DisplayName;
    import org.junit.jupiter.api.Test;
    import org.junit.jupiter.api.extension.ExtendWith;
    import org.mockito.InjectMocks;
    import org.mockito.Mock;
    import org.mockito.junit.jupiter.MockitoExtension;
    import org.springframework.test.util.ReflectionTestUtils;
    
    @ExtendWith(MockitoExtension.class)  // @SpringBootTest 대신 사용
    class OrderProcessServiceTest {
    
      @InjectMocks
      private OrderProcessService orderProcessService;
    
      @Mock
      private OrderRepository orderRepository;
    
      @Mock
      private ProductRepository productRepository;
    
      @Mock
      private OrderProductRepository orderProductRepository;
    
      private User testUser;
      private Product testProduct;
      private Order testOrder;
    
      @BeforeEach
      void setUp() {
        testUser = User.builder()
            .name("테스트사용자")
            .email("test@example.com")
            .passwordHash("hashedPassword")
            .build();
    
        ReflectionTestUtils.setField(testUser, "id", 1L);
    
        testProduct = Product.builder()
            .name("노트북")
            .price(new BigDecimal("1000000"))
            .stock(10)
            .build();
    
        ReflectionTestUtils.setField(testProduct, "id", 1L);
    
        testOrder = Order.builder()
            .user(testUser)
            .totalPrice(BigDecimal.ZERO)
            .status(OrderStatus.PENDING)
            .build();
    
        ReflectionTestUtils.setField(testOrder, "id", 1L);
      }
    }
    ```

**테스트 1: 재고가 충분한 상품을 구매하면 재고가 감소하고 구매가 성공한다**

- **검증 목표**: 이 테스트는 `OrderProcessService`의 `process` 메서드가 호출되었을 때, **재고가 충분한 상품에 대한 구매가 성공적으로 이루어지는지**를 검증합니다. 구체적으로는
  다음을 확인합니다:
    - 상품의 재고가 구매 수량만큼 **정확히 감소하는지**.
    - 총 구매 금액이 **올바르게 계산되는지**.
    - `productRepository`, `OrderRepository`, `OrderProductRepository`의 관련 메서드들이 **예상대로 호출되는지**.
- **테스트 코드 (`OrderProcessServiceTest.java`)**

    ```java
      @Test
      @DisplayName("재고가 충분한 상품을 주문하면 재고가 감소하고 구매가 성공한다")
      void process_should_decreaseStockAndSucceed_when_productInStock_gwt() {
        // Given
        OrderProductRequest orderItem = new OrderProductRequest();
        ReflectionTestUtils.setField(orderItem, "productId", 1L);
        ReflectionTestUtils.setField(orderItem, "quantity", 2);
    
        List<OrderProductRequest> orderItems = List.of(orderItem);
    
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(orderProductRepository.saveAll(anyList())).thenReturn(Collections.emptyList());
    
        // When
        Order result = orderProcessService.process(testUser, orderItems);
    
        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotalPrice()).isEqualTo(new BigDecimal("2000000")); // 1,000,000 * 2
        assertThat(testProduct.getStock()).isEqualTo(8); // 10 - 2
    
        verify(productRepository).findById(1L);
        verify(orderRepository).save(any(Order.class));
        verify(orderProductRepository).saveAll(anyList());
      }
    
    ```

이 테스트는 `OrderProcessService`의 핵심 비즈니스 로직(재고 감소 및 구매 처리)이 Mockito를 통해 **외부 의존성(리포지토리)의 실제 동작과 분리된 상태에서 올바르게 작동하는지**를
확인합니다.

**테스트 2: 잘못된 입력값 예외 처리 시나리오**

- **검증 목표**: 이 테스트는 **존재하지 않는 상품을 구매하려고 시도했을 때** `NoSuchElementException`이 의도한 대로 발생하는지 확인합니다. 또한, 예외 발생 시 서비스 내부의 특정
  동작(예: 불필요한 데이터 저장 시도)이 일어나지 않음을 검증합니다.
- **테스트 코드 (`OrderProcessServiceTest.java`)**

    ```java
      @Test
      @DisplayName("존재하지 않는 상품을 주문하려고 하면 NoSuchElementException이 발생한다")
      void process_should_throwNoSuchElementException_when_nonExistentProduct() {
        // Given
        OrderProductRequest orderItem = new OrderProductRequest();
        ReflectionTestUtils.setField(orderItem, "productId", 999L); // 존재하지 않는 상품 ID
        ReflectionTestUtils.setField(orderItem, "quantity", 1);
    
        List<OrderProductRequest> orderItems = List.of(orderItem);
    
        when(productRepository.findById(999L)).thenReturn(Optional.empty());
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
    
        // When & Then
        assertThrows(NoSuchElementException.class, () -> {
          orderProcessService.process(testUser, orderItems);
        });
    
        // 검증: 상품을 찾으려고 시도했는지 확인
        verify(productRepository).findById(999L);
    
        // 검증: Order는 생성되었지만, OrderProduct는 생성되지 않았는지 확인
        verify(orderRepository).save(any(Order.class));
        verify(orderProductRepository, never()).saveAll(anyList());
      }
    ```

이처럼 Mockito를 사용하면 외부 환경이나 다른 클래스의 동작에 영향을 받지 않는, 빠르고 안정적인 단위 테스트를 작성할 수 있습니다. 특히 `never()`를 사용하여 **특정 상황에서 특정 메서드가 호출되지
않아야 함**을 명확히 검증할 수 있습니다.

---

## 4. 좋은 단위 테스트 작성 패턴: 네이밍과 경계값 테스트 🎯

단순히 동작 여부만 확인하는 테스트를 넘어, 누가 읽어도 명확하고, 다양한 예외 상황까지 처리하는 견고한 테스트를 작성하는 것은 매우 중요합니다. 여기서는 전문적인 테스트를 위한 두 가지 핵심 패턴을 학습합니다.

### 테스트 케이스 네이밍 규칙: "테스트는 살아있는 명세서다"

테스트 메서드의 이름은 그 자체로 **'이 기능은 어떤 조건에서 어떻게 동작해야 한다'**는 요구사항 명세서가 되어야 합니다. 잘 지은 이름은 테스트의 목적을 즉시 알려주고, 실패 시 원인을 빠르게 파악하게
돕습니다.

- **추천 네이밍 형식: `메서드명_should_기대행위_when_조건`**
    - **`[메서드명]`**: 테스트하려는 대상 메서드의 이름입니다. (예: `process`)
    - **`should_[기대행위]`**: 해당 조건에서 메서드가 어떻게 동작해야 하는지 서술합니다. (예: `thenStockIsDecreased`,
      `thenThrowsNoSuchElementException`)
    - **`when_[조건]`**: 테스트가 진행되는 특정 조건이나 상황을 서술합니다. (예: `givenProductInStock`, `givenNonExistentProduct`)
- **네이밍 예시**
    - **`process_should_stockIsDecreased_when_productInStock`**
      (재고가 충분한 상품이 주어졌을 때, `process`는 재고를 감소시켜야 한다)
    - **`process_should_throwsNoSuchElementException_when_nonExistentProduct`**
      (존재하지 않는 상품이 주어졌을 때, `process`는 `NoSuchElementException`을 발생시켜야 한다)
    - **`process_should_stockBecomesZero_when_exactStockQuantity`**
      (정확히 재고만큼의 수량이 주어졌을 때, `process`는 재고를 0으로 만들어야 한다)
    - **`process_should_throwsOutOfStockException_when_zeroStock`**
      (재고가 0인 상품이 주어졌을 때, `process`는 `OUT_OF_STOCK_PRODUCT` 예외를 발생시켜야 한다)

### 테스트 커버리지 높이기: 경계값과 예외 상황

대부분의 버그는 일반적인 '성공 케이스'가 아닌, **예상치 못한 경계값이나 예외적인 상황**에서 발생합니다. 견고한 코드를 만들기 위해서는 이러한 **엣지 케이스(Edge Case)**를 집요하게 테스트해야
합니다.

**1. 경계 조건 테스트**

- **정의**: 입력값이 유효한 범위의 경계에 있거나 그 경계를 살짝 벗어났을 때, 코드가 의도대로 동작하는지 검증하는 테스트입니다.
- **주요 테스트 대상**:
    - **숫자**: `0`, `1`, `1`, 최댓값, 최솟값
    - **문자열**: `null`, 빈 문자열(`""`), 공백만 있는 문자열(`" "`)
    - **컬렉션**: 비어있는 리스트, 아이템이 하나만 있는 리스트
- **경계 조건 테스트 예제**: 상품의 현재 재고와 정확히 같은 수량을 감소시켰을 때, 최종 재고가 정확히 `0`이 되는지 검증합니다.

    ```java
      @Test
      @DisplayName("재고와 정확히 같은 수량을 주문하면 재고가 0이 된다")
      void process_should_stockBecomesZero_when_exactStockQuantityOrderd() {
        // Given
        OrderProductRequest orderItem = new OrderProductRequest();
        ReflectionTestUtils.setField(orderItem, "productId", 1L);
        ReflectionTestUtils.setField(orderItem, "quantity", 10); // 재고와 동일한 수량
    
        List<OrderProductRequest> orderItems = List.of(orderItem);
    
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder);
        when(orderProductRepository.saveAll(anyList())).thenReturn(Collections.emptyList());
    
        // When
        Order result = orderProcessService.process(testUser, orderItems);
    
        // Then
        assertThat(result).isNotNull();
        assertThat(testProduct.getStock()).isEqualTo(0); // 재고가 0이 되어야 함
    
        verify(productRepository).findById(1L);
        verify(orderRepository).save(any(Order.class));
        verify(orderProductRepository).saveAll(anyList());
      }
    ```

이 테스트는 '남은 재고가 0이 되는' 가장 **끝단의 경계 조건**을 검증함으로써, 재고 계산 로직의 정확성을 보장하는 데 도움을 줍니다. 이는 단순히 재고가 감소하는지 확인하는 것을 넘어, 특정 조건에서 예상되는
정확한 결과(0)를 확인하는 중요한 테스트입니다.

**2. 예외 상황 테스트**

- **정의**: 잘못된 입력값이나 비즈니스 규칙에 어긋나는 상황에서, 시스템이 의도한 대로 **예외(Exception)를 발생시키는지** 검증하는 테스트입니다.

- **핵심 도구**: `assertThrows()`
  JUnit 5에서 제공하는 이 메서드는 특정 예외가 발생하는 것을 보장하고, 발생한 예외 객체를 반환받아 추가적인 검증(예: 에러 메시지, 예외 코드 확인)을 가능하게 합니다.

- **예외 상황 테스트 예제**: 재고가 0인 상품을 구매하려고 할 때, 특정 비즈니스 예외(여기서는 `ServiceException`의 `OUT_OF_STOCK_PRODUCT` 코드)가 발생하는지 검증합니다.

    ```java
      @Test
      @DisplayName("재고가 0인 상품을 주문하려고 하면 OUT_OF_STOCK_PRODUCT 예외가 발생한다")
      void process_should_throwsOutOfStockException_when_zeroStock() {
        // Given
        testProduct = Product.builder()
            .name("품절상품")
            .price(new BigDecimal("1000000"))
            .stock(0) // 재고 0
            .build();
        ReflectionTestUtils.setField(testProduct, "id", 1L);
    
        OrderProductRequest orderItem = new OrderProductRequest();
        ReflectionTestUtils.setField(orderItem, "productId", 1L);
        ReflectionTestUtils.setField(orderItem, "quantity", 1);
    
        List<OrderProductRequest> orderItems = List.of(orderItem);
    
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(orderRepository.save(any(Order.class))).thenReturn(testOrder); // Mock 설정 추가
    
        // When & Then
        ServiceException exception = assertThrows(ServiceException.class, () -> {
          orderProcessService.process(testUser, orderItems);
        });
    
        assertThat(exception.getCode()).isEqualTo("OUT_OF_STOCK_PRODUCT");
        assertThat(testProduct.getStock()).isEqualTo(0); // 재고는 그대로 0
    
        verify(productRepository).findById(1L);
        verify(orderRepository, times(1)).save(any(Order.class)); // Order는 저장됨
        verify(orderProductRepository, never()).saveAll(anyList()); // OrderProduct는 저장되지 않음
      }
    ```

이처럼 명확한 네이밍 규칙과 꼼꼼한 경계/예외 테스트는, 우리 코드를 단순한 '동작하는 코드'에서 **'신뢰할 수 있는 코드'**로 만들어주는 핵심적인 습관입니다.

---

## 5. API 테스트: 보이지 않는 곳의 품질 보증하기 🔎

지금까지 단위 테스트로 메서드와 클래스 같은 작은 조각을 검증했다면, 이제는 그 조각들이 모여 만들어진 기능을 클라이언트의 입장에서 검증할 차례입니다. API 테스트는 백엔드 시스템의 심장부를 직접 검증하는 매우 중요한 활동입니다.

### API 테스트란 무엇인가?

**API (Application Programming Interface) 테스트**는 사용자 인터페이스 (UI)를 거치지 않고, 애플리케이션의 API 엔드포인트에 직접 요청
(Request)을 보내, 그에 대한 응답 (Response)이 기대한 대로 동작하는지 검증하는 과정입니다.

<aside>
💡

레스토랑에 비유해 봅시다.

- **UI 테스트**: 손님이 메뉴판을 보고, 웨이터에게 주문하고, 음식을 받는 전체 과정을 테스트하는 것입니다.
- **API 테스트**: 웨이터가 주방에 주문을 넣는 '주문서 시스템'을 테스트하는 것입니다. "스테이크, 미디움 레어"라는 주문 (Request)을 넣었을 때, 주방에서 정확한
  주문 확인 (Response)이 오는지 확인하는 과정이죠. 손님 (UI) 없이도 주방 (서버)의 핵심 기능이 잘 동작하는지 직접 확인할 수 있습니다.

</aside>

### API 테스트, 왜 중요한가?

1. **핵심 로직의 정확성 검증**: API는 애플리케이션의 실제 두뇌 역할을 합니다. API 테스트를 통해 비즈니스 로직, 데이터 계산, 외부 시스템 연동 등이 올바르게
   수행되는지 직접 검증하여 버그를 사전에 방지할 수 있습니다.
2. **시스템 안정성 및 신뢰도 확보**: 새로운 기능이 추가되거나 코드가 수정되었을 때, 기존 API들이 여전히 정상적으로 동작하는지 확인하는 **회귀 테스트
   (Regression Test)**가 가능합니다. 이는 변경으로 인한 예기치 못한 오류를 막아주는 튼튼한 '안전망' 역할을 합니다.
3. **효율적인 디버깅 및 원인 분석**: 화면에서 문제가 발생했을 때, 그것이 UI의 문제인지 아니면 서버 API의 문제인지 빠르게 판단할 수 있습니다. API를 직접
   테스트하여 "서버는 정상 응답을 주고 있다"는 사실을 확인하면, 문제의 원인을 프론트엔드에 한정하여 더 효율적으로 디버깅할 수 있습니다.

### 단위 테스트 (Unit Test) vs. API 테스트

두 테스트는 목적과 범위가 명확히 다릅니다. 앞서 1장의 비유를 다시 떠올려 보면, 단위 테스트가 '점화 플러그' 부품 하나를 정밀 검사하는 것이라면, API 테스트는 부품들을 조립한 '엔진'에 시동을 걸어보고 잘 돌아가는지 확인하는 과정입니다.

| **구분**        | **단위 테스트 (Unit Test)**          | **API 테스트 (API Test)**               |
|-----------------|--------------------------------------|-----------------------------------------|
| **테스트 대상** | 메서드, 클래스 등 **작은 코드 단위** | 특정 기능 전체의 **API 엔드포인트**     |
| **의존성**      | 외부 의존성을 배제 (Mock 객체 사용)  | DB, 외부 서비스 등 **실제 환경과 통합** |
| **목적**        | 내부 로직의 **정확성** 검증          | 클라이언트-서버 간 **통신과 흐름** 검증 |
| **속도**        | 매우 빠름                            | 상대적으로 느림 (네트워크, DB I/O 포함) |
| **도구**        | JUnit, Mockito 등                    | Postman, MockMvc 등                     |

- **단위 테스트 예시**: `calculateTotalPrice` 메서드가 올바른 계산을 하는지 검증 (2~4장에서 작성한 테스트와 같은 방식)

    ```java
    @Test
    void testCalculateTotalPrice() {
        // given
        OrderService orderService = new OrderService();
        // when
        BigDecimal result = orderService.calculateTotalPrice(new BigDecimal("10000"), 2);
        // then
        assertThat(result).isEqualTo(new BigDecimal("20000"));
    }
    ```

- **API 테스트 예시**: `/api/orders`로 주문 요청을 보냈을 때, 성공 응답과 함께 DB에 데이터가 잘 생성되는지 검증

    ```java
    [Request]
    POST /api/orders
    {
      "userId": 1,
      "productId": 101,
      "quantity": 2
    }
    
    [Response]
    201 Created
    {
      "result": true,
      "data": { "orderId": 507, "totalPrice": 20000 }
    }
    ```

**결론적으로**, 단위 테스트와 API 테스트는 서로를 대체할 수 없는 **상호 보완적인 관계**입니다. 잘 만들어진 부품 (단위 테스트)으로 튼튼한 완성품 (API 테스트)을
만들어야 고품질의 애플리케이션을 보장할 수 있습니다.

---

## 6. Postman으로 API 테스트하기: 첫 요청 보내보기 📮

### Postman이란 무엇이며, 왜 사용할까?

- **Postman이란?**
    - 개발한 API가 의도대로 잘 동작하는지 확인하기 위해, **가상의 클라이언트 (브라우저, 앱 등) 역할**을 해주는 GUI 기반의 API 테스트 도구입니다.
- **왜 필요한가?**
    - 브라우저 주소창에 URL을 입력하는 것은 `GET` 방식의 요청만 가능합니다. 데이터를 생성 (`POST`)하거나 수정 (`PUT`)하기 위해 **JSON 데이터를
      Body에 담아 보내는 등**의 복잡한 HTTP 요청은 브라우저만으로는 테스트할 수 없습니다. Postman은 이러한 모든 종류의 HTTP 요청을 손쉽게 만들고, 서버의
      응답을 상세하게 확인할 수 있게 해줍니다.

### Postman 기본 사용법: 화면 구성 살펴보기

Postman을 실행하고 새 요청 (`+` 버튼)을 만들면 다음과 같은 화면을 볼 수 있습니다.

1. **HTTP 메서드 선택**: `GET`, `POST`, `PUT`, `DELETE` 등 원하는 요청 방식을 선택하는 드롭다운 메뉴입니다.
2. **요청 URL 입력창**: API의 엔드포인트 주소 (예: `http://localhost:8080/api/orders`)를 입력합니다.
3. **요청 정보 탭**: 요청에 필요한 부가 정보를 설정하는 곳입니다.
    - **`Params`**: `?key=value` 형태의 쿼리 파라미터를 입력할 때 사용합니다.
    - **`Headers`**: `Content-Type: application/json`과 같이 HTTP 헤더를 설정합니다.
    - **`Body`**: `POST`, `PUT` 요청 시 서버로 보낼 데이터를 담는 곳입니다.
4. **`Send` 버튼**: 작성한 요청을 서버로 전송합니다.
5. **응답 창**: 서버로부터 받은 응답을 확인하는 곳입니다.
    - **`Body`**: 응답 데이터 (JSON, HTML 등)를 보여줍니다.
    - **`Status`**: `200 OK`, `201 Created`, `404 Not Found` 등 HTTP 상태 코드를 보여줍니다.

### Postman 실습: 주문 (Order) API 테스트하기

이전에 만든 주문 관련 API들을 Postman으로 직접 테스트해 봅시다.

**실습 1: 주문 생성 API 테스트 (`POST`)**

1. **메서드와 URL 설정**
    - `[1]` 메서드를 `POST`로 변경합니다.
    - `[2]` URL 입력창에 `http://localhost:8080/api/orders`를 입력합니다.
2. **요청 Body 작성**JSON
    - `[3]` **`Body`** 탭을 클릭합니다.
    - `raw` 라디오 버튼을 선택합니다.
    - 오른쪽 드롭다운 메뉴에서 `JSON`을 선택합니다.
    - 아래 JSON 데이터를 복사하여 Body 입력창에 붙여넣습니다.

    ```java
    {
      "userId": 1,
      "products": [
        {
          "productId": 1,
          "quantity": 2
        },
        {
          "productId": 2,
          "quantity": 1
        }
      ]
    }
    ```

3. **요청 보내기 및 결과 확인**
    - `[4]` **`Send`** 버튼을 클릭하여 요청을 보냅니다.
    - `[5]` 응답 창에서 아래와 같은 결과를 확인합니다.
        - **Status**: `200 Created`

**실습 2: 상품 목록 조회 API 테스트 (`GET`)**

1. **메서드와 URL 설정**
    - `[1]` 메서드를 `GET`으로 변경합니다.
    - `[2]` URL 입력창에 `http://localhost:8080/api/products`를 입력합니다.
2. **요청 보내기 및 결과 확인**
    - `Body`나 `Headers`는 별도로 설정할 필요가 없습니다.
    - `[4]` **`Send`** 버튼을 클릭합니다.
    - `[5]` 응답 창에서 아래와 같은 결과를 확인합니다.
        - **Status**: `200 OK`
        - **Body**: 상품 목록이 담긴 JSON 배열 데이터

<aside>
💡

**Tip: 컬렉션 (Collection) 활용**

좌측의 Collections 탭에서 새 컬렉션을 만들고, 테스트한 요청들을 저장해두면 나중에 다시 재사용하거나 팀원과 공유하기 매우 편리합니다.

</aside>

---

## 7. JUnit과 MockMvc로 API 테스트 자동화하기 🤖

Postman을 이용한 수동 테스트는 편리하지만, 코드가 변경될 때마다 매번 같은 테스트를 반복해야 하는 단점이 있습니다. **자동화된 API 테스트**는 이러한 반복 작업을
없애고, 코드 변경 후에도 기존 기능이 잘 동작하는지 (회귀 테스트) 빠르고 안정적으로 검증할 수 있게 해주는 필수적인 과정입니다.

### 왜 MockMvc를 사용한 테스트가 필요한가?

- **MockMvc란?**
    - Spring에서 제공하는 **'가짜 (Mock)' MVC 환경**을 만들어주는 테스트 도구입니다.
    - 실제 웹 서버를 실행하지 않고도, Controller에 HTTP 요청을 보내고 응답을 받는 과정을 시뮬레이션할 수 있습니다.
- **MockMvc의 장점**
    1. **자동화**: 테스트 코드를 한 번 작성해두면, 빌드 시점에 자동으로 실행되어 API의 안정성을 항상 검증할 수 있습니다.
    2. **빠른 피드백**: 실제 서버를 띄우는 것보다 훨씬 빠르게 테스트를 실행하고 결과를 확인할 수 있습니다.
    3. **통합 검증**: 클라이언트의 요청 데이터가 DTO로 변환되고, 유효성 검증을 거쳐, Controller와 Service 로직이 실행된 후, 최종 응답이 JSON으로
       만들어지는 **전체 웹 계층의 흐름을 통합적으로 테스트**할 수 있습니다.

### 테스트 환경 설정

API 테스트 코드를 작성하기 위해 먼저 필요한 라이브러리 의존성을 추가하고, 테스트 클래스에 기본 설정을 적용합니다.

**1. Gradle 의존성 추가**

Spring Boot 프로젝트에서는 `spring-boot-starter-test` 의존성 하나만 추가하면, API 테스트에 필요한 대부분의 라이브러리 (JUnit 5,
AssertJ, Mockito, MockMvc 등)가 한 번에 포함됩니다. 3장에서 Mockito를 위해 추가한 의존성이 있다면 별도로 추가할 것은 없습니다.

- **`build.gradle`**

    ```java
    dependencies {
        testImplementation 'org.springframework.boot:spring-boot-starter-test'
    }
    ```

**2. 테스트 클래스 기본 설정**

테스트를 실행할 클래스에는 아래 두 가지 어노테이션을 붙여, 테스트에 필요한 Spring 환경과 `MockMvc` 객체를 준비합니다.

```java
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc; // API 테스트를 위한 핵심 객체

    @Autowired
    private ObjectMapper objectMapper; // 객체를 JSON 문자열로 변환하기 위한 객체

    // ... 테스트 메서드 작성
}
```

- **`@SpringBootTest`**: 실제 애플리케이션처럼 모든 Bean을 IoC 컨테이너에 로드하여 통합 테스트 환경을 구성합니다.
- **`@AutoConfigureMockMvc`**: `MockMvc`를 DI 받을 수 있도록 설정하여, 서버를 실행하지 않고도 가짜 MVC 환경에서 API를 테스트할 수 있게
  해줍니다.
- **`ObjectMapper`**: 테스트에 사용할 요청 객체 (DTO)를 JSON 문자열로 변환할 때 유용합니다.

### MockMvc 테스트 코드 해부하기

`MockMvc` 테스트는 **"요청 (perform) → 검증 (andExpect)"** 의 흐름으로 구성됩니다.

```java
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderProductRequestTest;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderRequestTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc; // API 테스트를 위한 핵심 객체

    @Autowired
    private ObjectMapper objectMapper; // 객체를 JSON 문자열로 변환하기 위한 객체

    // 주문 생성 성공 테스트
    @Test
    void testCreateOrder_Success() throws Exception {
        // given: 테스트에 사용할 요청 DTO와 JSON Body 준비
        List<OrderProductRequestTest> orderProductRequestTests = new ArrayList<>();
        OrderProductRequestTest orderProductRequestTest = new OrderProductRequestTest(1L,
            10);
        orderProductRequestTests.add(orderProductRequestTest);

        OrderRequestTest request = new OrderRequestTest(1L, orderProductRequestTests);

        String requestBody = new ObjectMapper().writeValueAsString(request);

        // when & then: API를 호출하고 응답을 검증
        mockMvc.perform(post("/api/orders")               // 1. HTTP POST 요청을 /api/orders 로 보냄
                .contentType(MediaType.APPLICATION_JSON.toString())    // 2. 요청의 Content-Type을 JSON으로 설정
                .content(requestBody)                                  // 3. 요청 Body에 JSON 데이터 추가
                .accept(MediaType.APPLICATION_JSON.toString()))        // 4. 클라이언트가 JSON 응답을 기대함을 명시
            .andExpect(status().is(200))                           // 5. 응답 상태 코드가 200 Created 인지 검증
            .andExpect(jsonPath("$.result").value(true));    // 6. 응답 Body의 result 필드가 true인지 검증
    }

}
```

- **`jsonPath("$.필드명")`**: JSON 응답의 특정 필드에 접근하기 위한 표현식입니다. `$`는 JSON 전체를 의미합니다.

### 다양한 시나리오 테스트하기

API 테스트의 진정한 가치는 성공 케이스뿐만 아니라, 다양한 **실패 케이스**를 검증하는 데 있습니다.

- **시나리오 1: 유효성 검증 (Validation) 실패 테스트**
  사용자 ID가 누락된 요청을 보냈을 때, 올바른 에러 코드가 반환되는지 검증합니다.

    ```java
      @Test
      void testCreateOrder_Fail_MissingUserId() throws Exception {
        // given: userId가 null인 요청 DTO
        List<OrderProductRequestTest> orderProductRequestTests = new ArrayList<>();
        OrderProductRequestTest orderProductRequestTest = new OrderProductRequestTest(1L, 10);
        orderProductRequestTests.add(orderProductRequestTest);
    
        OrderRequestTest request = new OrderRequestTest(10L, null);
    
        String requestBody = new ObjectMapper().writeValueAsString(request);
    
        // when & then
        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON.toString())
                .content(requestBody))
            .andExpect(jsonPath("$.error.errorCode").value("NOT_FOUND_USER"));
      }
    ```

- **시나리오 2: 비즈니스 로직 실패 테스트**
  재고가 부족한 상품을 주문했을 때, 비즈니스 예외가 발생하고 올바른 에러 코드가 반환되는지 검증합니다.

    ```java
      @Test
      void testCreateOrder_Fail_InsufficientStock() throws Exception {
        // given: 재고(예: 5개)보다 많은 수량(예: 10개)을 주문하는 DTO
        List<OrderProductRequestTest> orderProductRequestTests = new ArrayList<>();
        OrderProductRequestTest orderProductRequestTest = new OrderProductRequestTest(1L,
            1000);
        orderProductRequestTests.add(orderProductRequestTest);
    
        OrderRequestTest request = new OrderRequestTest(1L, orderProductRequestTests);
    
        String requestBody = new ObjectMapper().writeValueAsString(request);
    
        // when & then
        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON.toString())
                .content(requestBody))
            .andExpect(jsonPath("$.error.errorCode").value("OUT_OF_STOCK_PRODUCT"));
      }
    ```

이처럼 `MockMvc`를 활용하면, 다양한 예외 상황에 대해 우리 API가 얼마나 안정적이고 예측 가능하게 동작하는지를 코드로 검증하고 보장할 수 있습니다.

---

## 8. 실습: 도메인 로직과 API 시나리오 테스트 작성하기 🧪

1. **Mockito** 없이, 순수한 **도메인 객체(`Entity`)**가 가진 비즈니스 로직을 직접 테스트할 수 있다.
2. `Service` 계층의 복잡한 로직을 테스트하기 전에, 그 근간이 되는 **핵심 엔티티의 동작을 검증**하는 것의 중요성을 이해한다.
3. **성공 케이스 (Happy Path)**뿐만 아니라, 재고 부족과 같은 **비즈니스 예외 상황 (Edge Case)**에 대한 테스트를 작성하여 코드의 안정성을 높일 수 있다.
4. API의 **유효성 검증 (Validation)** 실패 시, 서버가 올바른 상태 코드 (`400`)와 에러 메시지를 반환하는지 검증할 수 있다.
5. **비즈니스 규칙**에 따른 실패 (예: 존재하지 않는 데이터 조회) 시, 적절한 상태 코드와 에러 메시지를 반환하는지 검증할 수 있다.

### 주문 시, 상품 재고 관리 로직 검증 (`Product` 단위 테스트)

`Product` 엔티티의 `decreaseStock` 메서드가 다양한 경계값과 예외 상황에서 올바르게 동작하는지 검증합니다.

**시나리오 1.1: 정상적인 재고 감소 테스트**

- **검증 목표**: 현재 재고보다 적은 수량으로 감소를 요청했을 때, 재고가 정확히 계산되어 반영되는지 확인합니다.

**시나리오 1.2: 재고 부족 실패 테스트**

- **검증 목표**: 현재 재고보다 많은 수량으로 감소를 요청했을 때, 예외가 발생하고 기존 재고는 변경되지 않았음을 확인합니다.

### 회원가입 API 테스트 (`POST /api/users`)

**시나리오 2.1: 정상적인 회원가입 (성공 케이스)**

- **검증 목표**: 모든 필수 필드가 올바르게 입력되었을 때, 회원이 정상적으로 생성되고 `200` 상태 코드가 반환되는지 확인합니다.

**시나리오 2.2: 필수 필드 누락 (유효성 검증 실패 케이스)**

- **검증 목표**: 필수 값 (`email`)이 누락된 요청을 보냈을 때, API가 이를 거부하고 `400` 상태 코드와 함께 지정된 에러 (`VALIDATE_ERROR`)를
  반환하는지 확인합니다.

### 상품 삭제 API 테스트 (`DELETE /api/products/{id}`)

**시나리오 3.1: 정상적인 상품 삭제 (성공 케이스)**

- **검증 목표**: 존재하는 상품 ID로 삭제를 요청했을 때, 성공적으로 처리되고 `200` 상태 코드가 반환되는지 확인합니다.

**시나리오 3.2: 존재하지 않는 상품 삭제 (비즈니스 예외 케이스)**

- **검증 목표**: 존재하지 않는 상품 ID로 삭제를 요청했을 때, `400` 상태 코드와 함께 지정된 에러 (`NOT_FOUND_PRODUCT`)를 반환하는지 확인합니다.
