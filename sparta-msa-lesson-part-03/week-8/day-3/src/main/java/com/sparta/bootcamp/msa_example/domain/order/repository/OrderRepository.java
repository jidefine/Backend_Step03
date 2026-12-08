package com.sparta.bootcamp.msa_example.domain.order.repository;

import com.sparta.bootcamp.msa_example.domain.order.entity.Order;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

  Optional<Order> findByIdAndUser_Id(Long id, Long userId);

}
