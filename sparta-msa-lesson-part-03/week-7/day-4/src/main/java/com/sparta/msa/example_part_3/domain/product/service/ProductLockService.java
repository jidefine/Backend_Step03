package com.sparta.msa.example_part_3.domain.product.service;

import com.sparta.msa.example_part_3.domain.product.entity.Product;
import com.sparta.msa.example_part_3.domain.product.repository.ProductRepository;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductLockService {

  private final ProductRepository productRepository;

  @Transactional
  public void updateStockWithPessimisticLock(Long productId, Integer quantity) {
    Product product = productRepository.findByIdForUpdate(productId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    if (product.getStock() < quantity) {
      throw new DomainException(DomainExceptionCode.OUT_OF_STOCK_PRODUCT);
    }

    product.setStock(product.getStock() - quantity);
    productRepository.save(product);
  }

  @Transactional
  public void updateStockWithOptimisticLock(Long productId, int quantity) {
    Product product = productRepository.findByIdOrderById(productId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    if (product.getStock() < quantity) {
      throw new DomainException(DomainExceptionCode.OUT_OF_STOCK_PRODUCT);
    }

    product.setStock(product.getStock() - quantity);
    productRepository.save(product);
  }

}
