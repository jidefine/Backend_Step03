package com.sparta.msa.lesson.domain.order.repository;

import com.sparta.msa.lesson.domain.order.entity.Order;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository // Repository 역할 지정
public interface OrderRepository extends JpaRepository<Order, Long> {

//  List<Order> findAllByUser(User user);

  List<Order> findAllByUser_Id(Long userId);

  // Order와 연결되어 있는 User도 같이 조회해줘
  @Query("SELECT o FROM Order o JOIN FETCH o.user WHERE o.id = :orderId")
  Optional<Order> finByIdWithUser(Long orderId);
}
