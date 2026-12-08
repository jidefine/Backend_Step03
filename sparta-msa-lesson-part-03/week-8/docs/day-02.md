# 2일차. **리팩토링과 클린코드**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 좋은 개발자의 필수 역량인 **클린코드 작성법**과 **체계적인 리팩토링**을 한 번에 마스터합니다. 먼저 명확한 네이밍, 단일 책임 원칙(SRP), 중복 제거(DRY) 등 유지보수하기 좋은 코드를 만드는 핵심 원칙과 주석을 최소화하는 클린코드 작성법을 이해한 뒤, 이를 안전하게 실현하기 위한 '메서드 추출' 및 '클래스 분리' 등의 핵심 리팩토링 기법을 배웁니다. 
최종적으로는 복잡한 비즈니스 도메인의 문제점을 분석하여 가독성과 구조를 완벽하게 개선하는 종합 리팩토링 실습을 처음부터 끝까지 진행합니다.

</aside>

## **1. 개발자의 필수 역량, 리팩토링 마스터하기 🚀**

이 자료는 코드의 건강을 유지하고 프로젝트의 수명을 늘리는 핵심 기술, 리팩토링의 모든 것을 다룹니다. 개념부터 구체적인 실천 방법까지 학습하여 클린 코드를 작성하는 개발자로 거듭나 보세요.

### **리팩토링의 정의와 필요성**

**1 리팩토링이란? 💡**

- 리팩토링(Refactoring)이란, 애플리케이션의 **겉으로 보이는 동작은 그대로 유지**한 채, **코드의 내부 구조를 개선**하는 체계적인 과정입니다. 단순히 코드를 정리하는 것을 넘어, 코드의 가독성,
  유지보수성, 확장성을 극대화하여 장기적으로 소프트웨어의 가치를 높이는 엔지니어링 활동입니다.

**2 왜 리팩토링이 필요한가? 🤔**

초기에 잘 작성된 코드라도 비즈니스 요구사항 변경, 기능 추가, 긴급 수정 등이 반복되면 점차 복잡해지고 품질이 떨어집니다. 이를 **'코드 악취(Code Smell)'**라고 부르며, 방치할 경우 다음과 같은
문제를 일으킵니다.

- **유지보수 비용 증가**: 코드를 이해하는 데 오랜 시간이 걸리고, 작은 수정이 예상치 못한 버그(Side Effect)를 만듭니다.
- **개발 속도 저하**: 새로운 기능을 추가하기가 매우 어렵고 오래 걸립니다.
- **팀 협업 효율 감소**: 신규 팀원이 프로젝트에 적응하기 어렵고, 코드 파악에 많은 시간을 쏟게 됩니다.

따라서 리팩토링은 더 이상 선택이 아닌, **지속 가능한 소프트웨어 개발을 위한 필수 활동**입니다.

### **리팩토링의 핵심 목표와 실천 방법 🎯**

**코드 품질 개선: 중복 제거 및 일관성 확보**

가장 기본적이고 효과적인 리팩토링은 **중복 코드를 제거**하는 것입니다.

- **실천 방법: 메서드 추출 (Extract Method)**

  여러 곳에서 반복되는 로직을 하나의 공통 메서드로 뽑아내어 재사용합니다.

  **[BEFORE]**

    ```java
    public class OrderService {
        public void processNormalOrder(Order order) {
        
            // 배송비 계산 로직
            double shippingCost = Order.getPrice() * 0.1;
            if (order.getWeight() > 10) {
                shippingCost += 5.0;
            }
            
            order.setShippingCost(shippingCost);
            // ...이하 구매 처리 로직
        }
    
        public void processUrgentOrder(Order order) {
        
            // 동일한 배송비 계산 로직이 중복됨
            double shippingCost = order.getPrice() * 0.1;
            if (order.getWeight() > 10) {
                shippingCost += 5.0;
            }
            
            Order.setShippingCost(shippingCost);
            // ...이하 긴급 구매 처리 로직
        }
    }
    ```

  **[AFTER]**

    ```java
    public class OrderService {
        public void processNormalOrder(Order order) {
            calculateAndSetShippingCost(order); // 중복 로직을 메서드로 호출
            // ...이하 구매 처리 로직
        }
    
        public void processUrgentOrder(Order order) {
            calculateAndSetShippingCost(order); // 동일한 메서드 재사용
            // ...이하 긴급 구매 처리 로직
        }
    
        // 중복 코드를 하나의 메서드로 추출
        private void calculateAndSetShippingCost(Order order) {
            double shippingCost = Order.getPrice() * 0.1;
            if (order.getWeight() > 10) {
                shippingCost += 5.0;
            }
            order.setShippingCost(shippingCost);
        }
    }
    ```

  **✅ 기대 효과**: 배송비 정책이 변경될 경우 `calculateAndSetShippingCost` 메서드만 수정하면 되므로 **유지보수가 매우 용이**해집니다.

**유지보수성 향상: 단일 책임 원칙 적용**

하나의 클래스나 메서드가 너무 많은 일을 하고 있다면, 역할에 따라 분리해야 합니다.

- **실천 방법: 클래스 및 메서드 분리**

  **[BEFORE]**

    ```java
    // 구매 처리, 유효성 검사, DB 저장을 모두 수행하는 거대한 메서드
    public class OrderManager {
    
        public void processOrder(Order order) {
            // 1. 구매 유효성 검사
            if (order.getOrderId() == null || order.getItems().isEmpty()) {
                throw new IllegalArgumentException("잘못된 구매 정보입니다.");
            }
    
            // 2. 재고 확인
            for (Item item : order.getItems()) {
                if (inventory.getStock(item) <= 0) {
                    throw new RuntimeException("재고가 부족합니다.");
                }
            }
    
            // 3. 데이터베이스에 구매 정보 저장
            dbConnection.save(order);
    
            // 4. 이메일 발송
            emailSender.send(order.getCustomerEmail(), "구매가 완료되었습니다.");
        }
        
    }
    ```

  **[AFTER]**

    ```java
    public class OrderService {
    		
    		// 역할을 위임하여 로직을 명확하게 만듦
        private final OrderValidator validator;
        private final OrderRepository repository;
        private final NotificationService notificationService;
        
    }
    // 각 클래스는 자신의 책임만 수행한다.
    class OrderValidator { /* 유효성 검사 책임 */ }
    class OrderRepository { /* 데이터베이스 처리 책임 */ }
    class NotificationService { /* 알림 발송 책임 */ }
    ```

  **✅ 기대 효과**: 각 기능의 수정이 필요할 때 **해당 클래스만 보면 되므로 영향 범위 파악이 쉽고**, 테스트 코드 작성이 용이해집니다.

**효율적인 협업: 코드 가독성 향상**

팀원 누구나 코드의 의도를 쉽게 파악할 수 있도록 작성해야 합니다.

- **실천 방법: 명확한 이름 짓기 (Rename)**

  **[BEFORE]**

    ```java
    public class User {
        private Date d1; // 변수 이름으로 의도 파악 불가
    
        public void proc() { // 메서드 이름이 너무 모호함
            // ...
        }
    }
    ```

  **[AFTER]**

    ```java
    public class User {
        private Date registrationDate; // '등록일'이라는 의도가 명확히 드러남
    
        public void sendLoginConfirmationEmail() { // '로그인 확인 이메일 발송'이라는 동작이 명확함
            // ...
        }
    }
    ```

  **✅ 기대 효과**: 코드에 대한 불필요한 질문과 오해가 줄어들어 **팀 전체의 개발 생산성이 향상**됩니다.

---

## 2. 리팩토링 기법 이해: 더 나은 코드를 향한 실천 가이드 🛠️

리팩토링은 단순히 코드를 정리하는 것이 아니라, 명확한 목표를 가진 공학적인 활동입니다. 여기서는 실제 코드 예시를 통해 가장 널리 쓰이는 리팩토링 기법들을 학습합니다.

### 메서드 추출 (Extract Method)

- **상황**: 하나의 메서드가 너무 길고 여러 작업을 수행하여, 전체적인 흐름을 파악하기 어려울 때 (Code Smell: **Long Method**)
- **목표**: 메서드 내의 관련 있는 코드 덩어리를 별도의 메서드로 분리하여, 기존 메서드는 높은 수준의 요약처럼 보이게 하고, 각 작은 메서드는 단일 책임을 갖도록 만듭니다.

**[리팩토링 전]**

하나의 Order 메서드 안에서 구매 객체 생성, 상품 재고 확인, 구매 아이템 생성, 총액 계산 등 모든 작업이 섞여 있습니다.

```java

@Transactional
public Order createOrder(OrderRequest request) {
    // 1. 구매 객체 생성
    User user = userRepository.findById(request.getUserId()).orElseThrow();
    Order order = orderRepository.save(Order.builder().user(user).build());

    BigDecimal totalPrice = BigDecimal.ZERO;
    List<OrderProduct> orderProducts = new ArrayList<>();

    // 2. 구매 상품 처리 (재고 확인, 아이템 생성, 가격 계산)
    for (OrderProductRequest itemRequest : request.getProducts()) {
        Product product = productRepository.findById(itemRequest.getProductId()).orElseThrow();

        if (itemRequest.getQuantity() > product.getStock()) {
            throw new ServiceException(ServiceExceptionCode.OUT_OF_STOCK_PRODUCT);
        }

        product.reduceStock(itemRequest.getQuantity());
        OrderProduct orderProduct = OrderProduct.builder()
                .product(product)
                .order(order)
                .quantity(itemRequest.getQuantity())
                .price(product.getPrice())
                .build();

        orderProducts.add(orderProduct);
        totalPrice = totalPrice.add(
                product.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
    }

    // 3. 구매 정보 업데이트 및 저장
    order.setTotalPrice(totalPrice);
    orderProductRepository.saveAll(orderProducts);
    return order;
}
```

**[리팩토링 후]**

각 작업 단위를 별도의 private 메서드로 추출하여, Order 메서드는 전체적인 흐름만 보여줍니다.

```java

@Transactional
public Order Order(OrderRequest request) {
    // 이제 Order 메서드는 "무엇을 하는지" 명확히 보여준다.
    Order Order = createAndSaveOrder(request.getUserId());
    List<OrderItem> OrderItems = createAndProcessOrderItems(request.getItems(), Order);
    BigDecimal totalPrice = calculateTotalPrice(OrderItems);

    Order.setTotalPrice(totalPrice);
    return Order;
}

// 각 메서드는 "어떻게 하는지" 구체적인 책임을 가진다.
private Order createAndSaveOrder(Long userId) { /* ... */ }

private List<OrderItem> createAndProcessOrderItems(List<OrderItemRequest> itemRequests, Order Order) { /* ... */ }

private BigDecimal calculateTotalPrice(List<OrderItem> OrderItems) { /* ... */ }
```

**✅ 효과**: 메서드의 핵심 로직이 명확해져 **가독성이 향상**되고, 분리된 각 메서드는 다른 곳에서 **재사용**될 수 있습니다.

### 클래스 분리 (Extract Class)

- **상황**: 하나의 클래스가 너무 많은 책임과 역할을 가지고 있어 비대해졌을 때 (Code Smell: **God Class**)
- **목표**: 클래스의 책임이 단일 책임 원칙(SRP)을 만족하도록, 관련 있는 기능과 데이터를 별도의 클래스로 분리합니다.

**[리팩토링 전]**

OrderService가 구매의 큰 흐름, 사용자 조회, 구매 아이템 처리, 재고 검증, 가격 계산 등 너무 많은 책임을 가지고 있습니다.

```java

@Service
@RequiredArgsConstructor
public class OrderService {
    // ... 수많은 Repository 주입

    public Order Order(OrderRequest request) { /* ... */ }

    private void validateStock(Product product, int quantity) { /* ... */ }

    private BigDecimal calculateTotalPrice(List<OrderItem> items) { /* ... */ }
    // ... 기타 등등의 구매 관련 모든 메서드
}
```

**[리팩토링 후]**

OrderService는 구매의 큰 흐름을, OrderProcessService는 구매 처리의 세부 과정을 책임지도록 분리합니다.

```java
// OrderService.java - 구매의 시작과 사용자 관련 처리
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderProcessService OrderProcessService;
    private final UserRepository userRepository;

    @Transactional
    public Order Order(OrderRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_USER));

        return OrderProcessService.process(user, request.getOrderItems());
    }
}

// OrderProcessService.java - 실제 구매 아이템, 재고, 가격 등 세부 처리
@Service
@RequiredArgsConstructor
public class OrderProcessService {
    private final ProductRepository productRepository;
    private final OrderItemRepository OrderItemRepository;

    // ...
    @Transactional
    public Order process(User user, List<OrderProductRequest> OrderItems) {
        // ... 재고 확인, 아이템 생성, 가격 계산 등 세부 로직 ...
    }
}
```

**✅ 효과**: 각 클래스의 **역할이 명확**해지고, 다른 클래스와의 **결합도가 낮아져** 코드 수정 및 **단위 테스트**가 매우 용이해집니다.

### 상태와 행위: 함께? 혹은 따로? (도메인 모델링 관점)

엔티티는 단순히 데이터만 담는 그릇일까요, 아니면 관련된 행위까지 포함해야 할까요? 이는 두 가지 설계 패턴으로 나뉩니다.

**관점 1: 빈약한 도메인 모델 (Anemic Domain Model)**

엔티티는 오직 데이터(상태)와 `getter`/`setter`만 가지고, 모든 비즈니스 로직(행위)은 서비스 클래스에서 처리하는 방식입니다.

```java
// Order.java - 데이터만 가진다.
@Entity
@Getter
public class Order {

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    OrderStatus status;
    // ...
}

// OrderService.java - 모든 행위를 책임진다.
@Service
public class OrderService {
    @Transactional
    public void cancel(Long OrderId) {
        Order Order = OrderRepository.findById(OrderId)
                .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_Order));

        // 서비스 클래스에서 상태를 직접 변경
        if (Order.getStatus() != OrderStatus.PENDING) {
            throw new ServiceException(ServiceExceptionCode.CANNOT_CANCEL);
        }

        Order.setStatus(OrderStatus.CANCELED);
    }
}
```

- **장점**: 로직이 서비스 계층에 모여있어 흐름 파악이 단순하고, 전통적인 절차적 프로그래밍에 익숙한 개발자에게 친숙합니다.

**관점 2: 풍부한 도메인 모델 (Rich Domain Model)**

엔티티가 자신의 데이터와 관련된 행위를 직접 메서드로 가지는 방식입니다. 서비스는 이 엔티티의 행위를 호출하는 역할만 합니다.

```java
// Order.java - 자신의 상태와 관련된 행위를 직접 가진다.
@Entity
@Getter
public class Order {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    OrderStatus status;
    // ...

    // Setter를 막고, 의미 있는 메서드로 상태 변경을 제어
    public void cancelOrder() {
        if (this.status != OrderStatus.PENDING) {
            throw new ServiceException(ServiceExceptionCode.CANNOT_CANCEL);
        }
        this.status = OrderStatus.CANCELED;
    }
}

// OrderService.java - 엔티티에게 메시지를 보내 역할을 위임한다.
@Service
public class OrderService {

    @Transactional
    public void cancel(Long OrderId) {
        Order Order = OrderRepository.findById(OrderId)
                .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_Order));
        ;

        // 엔티티의 비즈니스 메서드 호출
        Order.cancelOrder();
    }
}
```

- **장점**: 데이터와 로직이 한 곳에 모여있어 **응집도가 높고**, 서비스 코드가 간결해집니다. 엔티티 스스로가 자신의 상태를 책임지는 ****설계입니다.

---

## 3. 클린코드: 좋은 코드를 넘어 위대한 코드로 📖

클린코드(Clean Code)는 단순히 '동작하는 코드'를 넘어, **누가 읽어도 이해하기 쉽고, 유지보수하기 용이하며, 변경에 유연하게 대처할 수 있는 잘 작성된 코드**를 의미합니다. 좋은 코드는 장기적으로
프로젝트의 성공을 좌우하는 핵심적인 자산입니다.

<aside>
💡

어지러운 방과 잘 정리된 도서관을 생각해보세요. 두 곳 모두 책(기능)을 가지고 있지만, 특정 책(코드 수정)을 찾아야 할 때의 경험은 하늘과 땅 차이입니다. 클린코드는 잘 정리된 도서관처럼, 원하는 것을 빠르고
정확하게 찾을 수 있게 해줍니다.

</aside>

### 클린코드의 3대 핵심 특징

클린코드는 여러 특징을 가지지만, 가장 중요한 세 가지는 다음과 같습니다.

**1. 명확한 네이밍 (Clear Naming)**

변수, 메서드, 클래스의 이름만으로도 그 역할과 의도를 명확하게 파악할 수 있어야 합니다.

- **BEFORE**: `d`, `list`, `proc()` 등 의미를 알 수 없는 축약어 사용

    ```java
    // 무슨 일을 하는지 짐작하기 어렵다.
    public class Svc {
        public int calc(List<Data> d_list, int p) {
            // ...
        }
    }
    ```

- **AFTER**: 역할과 의도를 드러내는 완전한 이름 사용

    ```java
    // 이름만으로도 '사용자 등급에 따라 배송비를 계산한다'는 의도가 보인다.
    public class ShippingService {
        public double calculateShippingFeeByUserGrade(List<ItemData> items, int userPoint) {
            // ...
        }
    }
    ```

**2. 중복 제거 (DRY: Don't Repeat Yourself)**

"반복하지 말라"는 원칙입니다. 동일하거나 유사한 코드가 여러 곳에 흩어져 있다면, 하나의 공통 메서드나 클래스로 추출하여 재사용해야 합니다. 중복을 제거하면 코드가 간결해지고, 수정이 필요할 때 단 한 곳만
변경하면 되므로 유지보수성이 극적으로 향상됩니다.

**3. 역할 분리 (SRP: Single Responsibility Principle)**

"단일 책임 원칙"입니다. 하나의 클래스나 메서드는 오직 하나의 책임(역할)만 가져야 합니다. 여러 책임을 가진 코드는 변경이 발생했을 때 예상치 못한 부분에 영향을 미칠 수 있습니다.

- **BAD**: `UserService`가 사용자 등록과 이메일 발송 책임을 모두 가짐
- **GOOD**: `UserService`는 사용자 등록만 책임지고, 이메일 발송은 `EmailService`에 위임함

### 코드 품질이 프로젝트에 미치는 영향

좋은 코드 품질은 단순한 미학을 넘어, 프로젝트의 속도와 안정성에 직접적인 영향을 미칩니다.

- **개발 속도**: "나쁜 코드는 개발 속도를 늦춘다"
    - 코드가 복잡하고 얽혀있으면, 작은 기능을 하나 추가하거나 수정하는 데도 전체 코드를 분석해야 하므로 시간이 오래 걸립니다. 깨끗하고 구조적인 코드는 **변경의 두려움을 없애고 개발 속도를 빠르게 유지**
      시켜 줍니다.
- **버그 감소**: "깨끗한 코드에는 버그가 숨을 곳이 없다"
    - 역할이 명확하게 분리된 코드는 각 부분을 독립적으로 테스트하기 쉽습니다. 로직이 단순하고 명확하면, 잠재적인 버그를 발견하고 수정하기도 훨씬 용이합니다. 주문 기능 수정이 환불 기능에 영향을 미치지 않는
      것처럼, **변경의 파급 효과를 최소화**할 수 있습니다.
- **협업 효율성**: "코드는 동료를 위한 소통 도구다"
    - 잘 작성된 코드는 그 자체로 훌륭한 문서 역할을 합니다. 팀원 누구나 코드를 쉽게 이해할 수 있으므로, 코드 리뷰가 효율적으로 진행되고 불필요한 질문과 오해가 줄어듭니다. 이는 **팀 전체의 생산성 향상
      **으로 이어집니다.

추가적으로, 코드 품질이 높으면 **테스트 코드를 작성하기 용이**해지며, 이는 결국 안정적인 자동화 배포(CI/CD) 파이프라인 구축의 기반이 됩니다.

---

## 4. 클린코드 작성 원칙: 읽기 쉽고 유지보수하기 좋은 코드 만들기 ✍️

클린코드는 단순히 '동작하는 코드'를 넘어, 동료와 미래의 내가 쉽게 이해하고, 안전하게 수정하며, 유연하게 확장할 수 있는 코드를 의미합니다. 좋은 개발자는 항상 클린코드를 지향합니다.

### 네이밍 규칙: "이름은 곧 정보다"

변수, 메서드, 클래스의 이름은 그 자체로 주석의 역할을 해야 합니다.

- **좋은 이름의 특징**
    - **의도를 명확히 하라**: `process()`처럼 모호한 이름 대신, `approveOrderAndNotifyUser()`처럼 구체적인 동작을 나타냅니다.
    - **일관성을 유지하라**: 한 곳에서 `customerId`라고 썼다면, 다른 곳에서 `cId`나 `user_id`로 쓰지 않고 일관성을 지킵니다.
    - **축약하지 마라**: `cnt`, `proc`, `reqDto` 같은 축약어는 당장은 편해 보이지만, 코드의 맥락을 모르는 사람에게는 암호와 같습니다. `OrderCount`,
      `processOrder`, `OrderRequest`처럼 명확히 표현합니다.
- **예제**

    ```java
    // 나쁜 예 👎
    public class Svc {
        public int calc(List<Data> d_list, double d_rate) { /*...*/ }
    }
    
    // 좋은 예 👍
    public class OrderService {
        public BigDecimal calculateTotalPriceWithDiscount(List<OrderItem> items, double discountRate) { /*...*/ }
    }
    ```

### 단일 책임 원칙 (SRP): "한 놈만 팬다"

하나의 메서드, 하나의 클래스는 **오직 하나의 책임**만 가져야 합니다. 여러 책임을 가진 코드는 하나를 수정했을 때 예상치 못한 다른 곳에서 버그가 발생할 확률이 높습니다.

- **실천 방법**: 역할에 따라 메서드와 클래스를 적극적으로 분리합니다.
- **적용 전**: `processOrder` 메서드가 유효성 검증, 총액 계산, 데이터 저장 등 너무 많은 책임을 가지고 있습니다.

    ```java
    public void processOrder(Long orderId) {
        // 1. 상태 검증
        if (orderId == null) {
            throw new IllegalArgumentException("잘못된 구매 정보입니다.");
        }
        // 2. 총액 계산
        BigDecimal total = calculateTotal(orderId);
        // 3. 데이터 저장
        saveOrder(orderId, total);
    }
    ```

- **적용 후**: 각 책임을 별도의 메서드로 분리하여, `processOrder`는 전체적인 흐름만 보여줍니다.

    ```java
    public void processOrder(Long orderId) {
        validateOrderId(orderId);         // 책임 1: 유효성 검증
        BigDecimal total = calculateTotal(orderId);  // 책임 2: 총액 계산
        OrderRepository.save(orderId, total); // 책임 3: 데이터 저장
    }
    
    private void validateOrderId(Long orderId) { /*...*/ }
    private BigDecimal calculateTotal(Long orderId) { /*...*/ }
    ```

  **✅ 효과**: 각 기능이 독립적이므로 **수정이 용이**하고, **단위 테스트**가 매우 간단해집니다.

### 중복 코드 최소화 (DRY): "같은 말은 한 번만"

"반복하지 말라(Don't Repeat Yourself)"는 원칙입니다. 중복 코드는 유지보수의 가장 큰 적입니다.

- **실천 방법**: 여러 곳에서 사용되는 동일한 로직은 별도의 공통 메서드로 추출합니다.
- **적용 전**: `배송 계산 로직`이 여러 메서드에 중복되어 있습니다.

    ```java
    public class OrderService {
        public void processNormalOrder(Order order) {
        
            // 배송비 계산 로직
            double shippingCost = order.getPrice() * 0.1;
            if (order.getWeight() > 10) {
                shippingCost += 5.0;
            }
            
            order.setShippingCost(shippingCost);
            // ...이하 구매 처리 로직
        }
    
        public void processUrgentOrder(Order order) {
        
            // 동일한 배송비 계산 로직이 중복됨
            double shippingCost = order.getPrice() * 0.1;
            if (order.getWeight() > 10) {
                shippingCost += 5.0;
            }
            
            order.setShippingCost(shippingCost);
            // ...이하 긴급 구매 처리 로직
        }
    }
    ```

- **적용 후**: 중복되는 로직을 `calculateAndSetShippingCost`라는 메서드로 추출하여 재사용합니다.

    ```java
    public class OrderService {
        public void processNormalOrder(Order order) {
            calculateAndSetShippingCost(order); // 중복 로직을 메서드로 호출
            // ...이하 구매 처리 로직
        }
    
        public void processUrgentOrder(Order order) {
            calculateAndSetShippingCost(order); // 동일한 메서드 재사용
            // ...이하 긴급 구매 처리 로직
        }
    
        // 중복 코드를 하나의 메서드로 추출
        private void calculateAndSetShippingCost(Order order) {
            double shippingCost = Order.getPrice() * 0.1;
            if (Order.getWeight() > 10) {
                shippingCost += 5.0;
            }
            order.setShippingCost(shippingCost);
        }
    }
    ```

  **✅ 효과**: 정책이 변경될 경우, 이제 `calculateAndSetShippingCost` **메서드 한 곳만 수정**하면 됩니다.

### 코드 가독성 향상: "미래의 나를 위한 배려"

코드는 컴퓨터뿐만 아니라 사람도 읽어야 합니다. 적절한 서식과 구조는 가독성을 크게 향상시킵니다.

- **적절한 공백과 줄 바꿈**: 서로 다른 역할을 하는 코드 블록 사이에는 한 줄의 공백을 두어 논리적으로 분리합니다.

    ```java
    public void someMethod() {
        // 데이터 준비 로직...
        prepareData();
    
        // 핵심 실행 로직...
        executeBusinessLogic();
    
        // 후처리 로직...
        logResult();
    }
    ```

- **일관된 코드 정렬**: IDE의 코드 포맷터(IntelliJ: `Ctrl+Alt+L` 또는 `Cmd+Option+L`)를 생활화하여, 팀 전체가 일관된 코드 스타일을 유지합니다.
- **짧은 메서드 유지**: 하나의 메서드는 **한 화면에 들어오는 길이(보통 20줄 내외)**를 유지하는 것이 좋습니다. 메서드가 길어진다는 것은 너무 많은 일을 하고 있다는 신호이며, 리팩토링(메서드 추출 등)
  을 고려해야 할 때입니다.

---

## 5. 주석의 활용과 최소화: 좋은 코드의 목소리 💬

클린코드의 저자 로버트 C. 마틴은 **"코드로 의도를 표현하지 못할 때, 주석을 사용하라. 주석은 실패의 산물이다."** 라고 말했습니다. 이 말처럼, 가장 좋은 코드는 주석 없이도 쉽게 읽히고 이해되는
코드입니다. 주석은 코드의 부족함을 채우는 최후의 수단으로 신중하게 사용해야 합니다.

### 좋은 주석 vs. 나쁜 주석

**나쁜 주석: 코드를 어지럽히는 소음 🔇**

나쁜 주석은 코드의 가독성을 해치고, 오히려 혼란을 주거나 거짓말을 하기도 합니다.

- **코드를 그대로 설명하는 주석**

  가장 흔한 나쁜 주석입니다. 코드를 읽으면 알 수 있는 내용을 굳이 말로 반복합니다.

    ```java
    // 나쁜 예 👎
    // Order의 상태가 PENDING인지 확인
    if (Order.getStatus().equals(OrderStatus.PENDING)) { ... }
    ```

  `if`문 자체로 의미가 명확하므로 주석은 불필요한 소음일 뿐입니다.

- **거짓말을 하는 주석**

  코드가 수정될 때 주석은 잊히기 쉽습니다. 실제 코드와 다른 내용을 담고 있는 주석은 없는 것보다 못하며, 버그의 원인이 될 수 있습니다.

- **의무적으로 다는 주석**

  모든 메서드에 주석을 달아야 한다는 규칙 때문에 의미 없이 추가된 주석입니다.

    ```java
    /**
     * @author a.heo
     * @since 2025-06-10
     * @return Order 객체
     */
    public Order getOrder() { ... } // 너무나 당연한 내용
    ```

**좋은 주석: 코드의 부족함을 채우는 정보 💡**

좋은 주석은 코드가 표현하지 못하는 **'왜(Why)'**와 **'배경(Context)'**을 설명합니다.

- **의도를 설명하는 주석**

  왜 이렇게 코드를 작성해야만 했는지, 그 배경을 설명합니다.

    ```java
    // 특정 외부 라이브러리의 버그로 인해, ID를 먼저 flush해야만 정상 동작함
    entityManager.flush();
    ```

- **결과를 경고하는 주석**

  메서드 사용 시 발생할 수 있는 부작용을 경고합니다.

    ```java
    // 주의: 이 메서드는 실행 시간이 매우 깁니다. 비동기로 호출하는 것을 권장합니다.
    public void processLargeData() { ... }
    ```

- **TODO 주석**

  지금 당장 처리하기는 어렵지만, 앞으로 개선해야 할 부분을 메모할 때 사용합니다. IDE는 TODO 주석을 모아서 보여주는 기능을 제공하여 관리가 용이합니다.

    ```java
    // TODO: 현재는 할인율이 고정되어 있지만, 추후 사용자 등급별로 변경해야 함
    BigDecimal discountPrice = price.multiply(new BigDecimal("0.9"));
    ```

### 주석을 최소화하는 방법: 코드가 스스로 말하게 하라

가장 좋은 코드는 주석이 필요 없는 '**자체 설명 코드(Self-Documenting Code)'**입니다.

**명확한 이름 짓기 (Rename)**

변수나 메서드의 이름을 통해 코드의 의도를 명확히 전달하면, 주석이 필요 없어집니다.

- **BEFORE**: `if` 조건이 무엇을 의미하는지 한 번 더 생각해야 합니다.

    ```java
    if (order.getStatus().equals(OrderStatus.PENDING)) {
        // ...
    }
    ```

- **AFTER**: 메서드 이름 자체가 조건문의 의도를 설명해줍니다.

    ```java
    // 메서드 이름만으로 '구매 대기 상태인가?'라는 의미가 명확히 전달됨
    if (isPending(order)) {
        // ...
    }
    
    private boolean isPending(Order order) {
        return order.getStatus().equals(OrderStatus.PENDING);
    }
    ```

**함수 추출 (Extract Function/Method)**

복잡한 조건식이나 코드 덩어리를, 그 의도를 설명하는 이름을 가진 함수로 추출합니다.

- **BEFORE**: 이 `if`문이 '할인 적용 대상'인지 알려면 전체 로직을 읽어야 합니다.

    ```java
    if (order.getStatus() == OrderStatus.COMPLETED && order.getTotalPrice().compareTo(BigDecimal.valueOf(10000)) > 0) {
        applyDiscount(order);
    }
    ```

- **AFTER**: 복잡한 조건식을 하나의 메서드로 추출하여, 코드의 가독성을 높입니다.

    ```java
    // if문이 "할인 적용 대상인가?" 라고 자연스럽게 읽힘
    if (isEligibleForDiscount(order)) {
        applyDiscount(order);
    }
    
    private boolean isEligibleForDiscount(Order order) {
        return Order.isCompleted() && Order.isPriceGreaterThan(10000);
    }
    ```

<aside>
💡

**좋은 코드는 주석이 필요 없습니다.** 코드로 의도를 표현하는 것을 최우선으로 하고, 그것이 불가능할 때만 최후의 수단으로 좋은 주석을 사용해야 합니다.

</aside>

---

## 4. 실습: 구매(Order) 로직 리팩토링하기 💻

### 핵심 달성 목표

1. 하나의 메서드에 집중된 복잡한 로직(Code Smell: **Long Method**)을 식별할 수 있다.
2. **메서드 추출(Extract Method)** 기법을 사용하여 코드의 가독성과 재사용성을 높일 수 있다.
3. **클래스 분리(Extract Class)** 기법을 통해 단일 책임 원칙(SRP)에 따라 클래스의 역할을 명확히 나눌 수 있다.

**1단계: 문제 분석 및 시작 코드 확인**

먼저, 리팩토링이 필요한 아래의 `OrderService` 코드를 살펴봅니다. `createOrder()` 메서드 하나가 사용자 조회, 구매 생성, 재고 확인 및 감소, 구매 항목 생성, 총액 계산 등 너무 많은
책임을 가지고 있어 코드를 한눈에 이해하기 어렵습니다.

- **리팩토링 전 코드 (`OrderService.java`)**

    ```java
    @Service
    @RequiredArgsConstructor
    public class OrderService {
        private final OrderRepository orderRepository;
        private final OrderItemRepository orderItemRepository;
        private final ProductRepository productRepository;
        private final UserRepository userRepository;
    
      @Transactional
      public Order createOrder(OrderRequest request) {
        // 1. 구매 객체 생성
        User user = userRepository.findById(request.getUserId()).orElseThrow();
        Order order = orderRepository.save(Order.builder().user(user).build());
    
        BigDecimal totalPrice = BigDecimal.ZERO;
        List<OrderProduct> orderProducts = new ArrayList<>();
    
        // 2. 구매 상품 처리 (재고 확인, 아이템 생성, 가격 계산)
        for (OrderProductRequest itemRequest : request.getProducts()) {
          Product product = productRepository.findById(itemRequest.getProductId()).orElseThrow();
    
          if (itemRequest.getQuantity() > product.getStock()) {
            throw new ServiceException(ServiceExceptionCode.OUT_OF_STOCK_PRODUCT);
          }
    
          product.reduceStock(itemRequest.getQuantity());
          OrderProduct orderProduct = OrderProduct.builder()
              .product(product)
              .order(order)
              .quantity(itemRequest.getQuantity())
              .price(product.getPrice())
              .build();
    
          orderProducts.add(orderProduct);
          totalPrice = totalPrice.add(
              product.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
        }
    
        // 3. 구매 정보 업데이트 및 저장
        order.setTotalPrice(totalPrice);
        orderProductRepository.saveAll(orderProducts);
        return order;
      }
    }
    ```

**2단계: 메서드 추출(Extract Method)로 가독성 높이기**

`createOrder()` 메서드 내부의 각 논리적인 단계를 별도의 private 메서드로 추출합니다.

- **요구사항**: 아래와 같이 각 기능 단위를 메서드로 분리하여, `Order()` 메서드가 전체적인 흐름만 보여주도록 구조를 변경합니다.

**3단계: 클래스 분리(Extract Class)로 책임 분리하기**

`OrderService`가 여전히 너무 많은 책임을 가지고 있습니다. '구매의 세부 처리 과정'을 담당하는 `OrderProcessService`를 새로 만들어 책임을 분리합니다.

- **요구사항**:
    1. `OrderProcessService` 클래스를 새로 생성합니다.
    2. 2단계에서 만들었던 private 메서드들(`createAndProcessOrderItems`, `calculateTotalPrice` 등)을 `OrderProcessService`로 이동시키고
       `public`으로 변경합니다.
    3. `OrderService`는 `OrderProcessService`를 주입받아, 세부 로직을 위임하도록 코드를 최종 수정합니다.

**4단계: 리팩토링 효과 검토**

- **가독성 향상**: 각 클래스와 메서드가 단일 책임을 가지므로 코드의 의도를 이해하기 훨씬 쉬워졌습니다.
- **유지보수성 개선**: 재고 정책이나 가격 계산 방식이 변경될 경우, `OrderProcessService`만 수정하면 되므로 변경의 영향 범위가 명확해지고 작아졌습니다.
- **테스트 용이성 향상**: `OrderProcessService`의 각 기능을 독립적으로 단위 테스트할 수 있게 되었습니다.

---

## 6. 💻 실습: 주문 취소 기능 구현하기 (리팩토링 원칙 적용)

1. 복잡한 비즈니스 로직을 **단일 책임 원칙(SRP)**에 따라 여러 **메서드와 클래스로 분리**하여 설계할 수 있다.
2. 트랜잭션의 부분적인 실패를 감지하고, 데이터의 상태(예: `FAILED`)를 기록하는 방법을 이해한다.
3. 도메인 로직을 역할(흐름 제어, 세부 처리)에 따라 **서비스 계층을 분리**하여 코드의 가독성, 유지보수성, 테스트 용이성을 높일 수 있다.

**사전 준비**

- 이전 실습에서 만든 `Order`, `OrderProduct`, `Product` 엔티티와 각 Repository가 준비되어 있다고 가정합니다.

### **1단계: 책임 분리 설계 - 왜 서비스를 두 개로 나눌까?**

부분 환불 기능은 '사용자 권한 확인', '환불 상태 관리', '재고 검증', '금액 계산', '데이터 저장' 등 여러 책임이 섞여 있습니다. 이를 하나의 서비스에 모두 구현하면 'God 클래스'가 되어 유지보수가
어려워집니다. 따라서 다음과 같이 책임을 분리하여 설계합니다.

- **`PuchaseService` (오케스트레이터/지휘자)**: 전체적인 흐름을 관리합니다. 사용자 권한을 확인하고, 트랜잭션의 시작과 최종 상태(성공/실패)를 기록하는 **상위 수준의 책임**을 가집니다.
  복잡한 계산이나 검증은 **`OrderCancelService`**에 위임합니다.
- `OrderCancelService` **(워커/실무자)**: 실제 **세부적인 비즈니스 로직**을 담당합니다. 전달받은 데이터를 바탕으로 재고를 검증하고,  `Product`의 수량을 변경하는 등 **낮은
  수준의 책임**을 가집니다. `@Transactional`을 통해 이 과정의 원자성을 보장합니다.

### **2단계: 세부 로직 구현 (**`OrderCancelService`**)**

먼저, 실제 환불 처리를 담당하는 '실무자' 서비스부터 구현합니다. 이 서비스는 오직 전달받은 데이터를 처리하는 책임에만 집중합니다.

- **`OrderCancelService.java` 작성**

    ```java
    @Service
    @RequiredArgsConstructor
    @Transactional
    public class OrderCancelService {
    
      private final OrderRepository orderRepository;
      private final OrderProductRepository orderProductRepository;
      private final ProductRepository productRepository;
    
      @Transactional
      public OrderCancelResponse cancelOrder(Long orderId, Long userId) {
        // 1. 주문 정보 조회 및 권한 확인
        Order order = orderRepository.findByIdAndUser_Id(orderId, userId)
            .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_ORDER));
    
        // 2. 취소 가능 여부 확인 및 상태 변경
        validateOrderStatus(order);
    
        // 3. 주문 상품 목록 조회
        List<OrderProduct> orderProducts = orderProductRepository.findByOrder_Id(
            orderId);
    
        // 4. 재고 복원
        restoreProductStock(orderProducts);
    
        List<OrderProductResponse> orderProductResponses = getOrderProductResponses(
            orderProducts);
    
        return OrderCancelResponse.builder()
            .orderId(order.getId())
            .status(order.getStatus())
            .cancelledAt(order.getUpdatedAt())
            .cancelledProducts(orderProductResponses)
            .message(Constants.ORDER_CANCEL_MESSAGE)
            .build();
      }
    
      private void restoreProductStock(List<OrderProduct> orderProducts) {
        for (OrderProduct orderProduct : orderProducts) {
          Product product = orderProduct.getProduct();
    
          // 재고 복원 (현재 재고 + 취소된 수량)
          product.increaseStock(orderProduct.getQuantity());
    
          productRepository.save(product);
        }
      }
    
      private void validateOrderStatus(Order order) {
        if (order.getStatus() != OrderStatus.PENDING) {
          throw new ServiceException(ServiceExceptionCode.CANNOT_CANCEL);
        }
        order.setStatus(OrderStatus.CANCELED);
      }
    
      private List<OrderProductResponse> getOrderProductResponses(
          List<OrderProduct> orderProducts) {
        return orderProducts.stream()
            .map((orderProduct) -> {
              Product product = orderProduct.getProduct();
              BigDecimal totalPrice = orderProduct.getPrice()
                  .multiply(BigDecimal.valueOf(orderProduct.getQuantity()));
    
              return OrderProductResponse.builder()
                  .productId(product.getId())
                  .productName(product.getName())
                  .quantity(orderProduct.getQuantity())
                  .price(orderProduct.getPrice())
                  .totalPrice(totalPrice)
                  .build();
            }).toList();
      }
    }
    ```

### **3단계: 전체 흐름 구현 (`OrderService`)**

이제 '지휘자' 역할을 하는 **`OrderService`**를 구현하여, `OrderCancelService`를 호출하고 전체 트랜잭션의 성공/실패를 관리합니다.

- **`OrderService.java` 작성**

    ```java
    @Service
    @RequiredArgsConstructor
    public class OrderService {
    
      private final OrderProcessService OrderProcessService;
      private final OrderCancelService OrderCancelService;
    
      private final UserRepository userRepository;
      private final OrderRepository OrderRepository;
    
      @Transactional
      public Order order(OrderRequest request) {
        User user = userRepository.findById(request.getUserId())
            .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_USER));
    
        return orderProcessService.process(user, request.getProducts());
      }
    
      @Transactional
      public OrderCancelResponse cancel(OrderCancelRequest request) {
        // user 검증은 Auth 에서 수행 했다고 가정
        return orderCancelService.cancelOrder(request.getOrderId(), request.getUserId());
      }
    
    }
    ```