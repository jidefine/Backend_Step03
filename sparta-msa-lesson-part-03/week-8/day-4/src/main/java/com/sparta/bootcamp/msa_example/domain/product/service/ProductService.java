package com.sparta.bootcamp.msa_example.domain.product.service;

import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.domain.category.entity.Category;
import com.sparta.bootcamp.msa_example.domain.category.repository.CategoryRepository;
import com.sparta.bootcamp.msa_example.domain.product.dto.ProductRequest;
import com.sparta.bootcamp.msa_example.domain.product.dto.ProductResponse;
import com.sparta.bootcamp.msa_example.domain.product.dto.ProductSearchResponse;
import com.sparta.bootcamp.msa_example.domain.product.entity.Product;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductRepository;
import com.sparta.bootcamp.msa_example.domain.product.repository.ProductSearchRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProductService {

  private final ProductRepository productRepository;
  private final ProductSearchRepository productSearchRepository;
  private final CategoryRepository categoryRepository;

  @Transactional
  public List<ProductResponse> getAll() {
    return productRepository.findAll().stream()
        .map((product -> ProductResponse.builder()
            .id(product.getId())
            .categoryId(product.getCategory().getId())
            .name(product.getName())
            .description(product.getDescription())
            .price(product.getPrice())
            .stock(product.getStock())
            .createdAt(product.getCreatedAt())
            .build()))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<ProductSearchResponse> search(String name, String sort) {
    if (StringUtils.hasText(name)) {
      return productSearchRepository.searchByName(name);
    }
    return productSearchRepository.searchAll(sort);
  }

  @Transactional
  public ProductResponse getById(Long id) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_PRODUCT));

    return ProductResponse.builder()
        .id(product.getId())
        .categoryId(product.getCategory().getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(product.getPrice())
        .stock(product.getStock())
        .createdAt(product.getCreatedAt())
        .build();
  }

  @Transactional
  public void save(ProductRequest request) {
    Category category = categoryRepository.findById(request.getCategoryId())
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_PRODUCT));

    productRepository.save(Product.builder()
        .category(category)
        .name(request.getName())
        .description(request.getDescription())
        .price(request.getPrice())
        .stock(request.getStock())
        .build());
  }

  @Transactional
  public void delete(Long id) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_PRODUCT));

    productRepository.delete(product);
  }

}
