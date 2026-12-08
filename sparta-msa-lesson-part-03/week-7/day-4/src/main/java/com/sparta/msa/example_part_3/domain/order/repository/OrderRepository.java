package com.sparta.msa.example_part_3.domain.order.repository;

import com.sparta.msa.example_part_3.domain.order.entity.Order;
import io.lettuce.core.dynamic.annotation.Param;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

  Optional<Order> findByIdAndUser_Id(Long id, Long userId);

  @Modifying(clearAutomatically = true)
  @Query("UPDATE Order p SET p.status = 'COMPLETED' WHERE p.createdAt < :date AND p.status = 'PENDING'")
  int bulkUpdateStatus(@Param("date") LocalDateTime date);

}
