package com.sparta.msa.example_part_3.domain.product.repository;

import com.sparta.msa.example_part_3.domain.product.entity.Product;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

  @Query("SELECT p FROM Product p JOIN FETCH p.category")
  Page<Product> findAllWithCategory(Pageable categoryId);

  List<Product> findAllByStockGreaterThan(Integer stock);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<Product> findFirstByName(String name);

  @Lock(LockModeType.OPTIMISTIC)
  Optional<Product> findByIdOrderById(Long productId);

  @Lock(LockModeType.OPTIMISTIC)
  Optional<Product> findFirstByNameOrderById(String name);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT p FROM Product p WHERE p.id = :id")
  Optional<Product> findByIdForUpdate(@Param("id") Long id);

}
