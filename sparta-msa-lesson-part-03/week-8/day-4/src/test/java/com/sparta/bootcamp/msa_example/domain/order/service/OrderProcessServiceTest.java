package com.sparta.bootcamp.msa_example.domain.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sparta.bootcamp.msa_example.common.enums.OrderStatus;
import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.domain.order.dto.OrderProductRequest;
import com.sparta.bootcamp.msa_example.domain.order.entity.Order;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderProductRepository;
import com.sparta.bootcamp.msa_example.domain.order.repository.OrderRepository;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import com.sparta.bootcamp.msa_example.domain.user.entity.User;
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

  // === 경계선 테스트 ===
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

  // === 실패 케이스 테스트 ===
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
}