package com.sparta.bootcamp.msa_example.domain.order.repository;

import com.sparta.bootcamp.msa_example.domain.order.entity.OrderProduct;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderProductRepository extends JpaRepository<OrderProduct, Long> {

  List<OrderProduct> findByOrder_Id(Long orderId);

}
