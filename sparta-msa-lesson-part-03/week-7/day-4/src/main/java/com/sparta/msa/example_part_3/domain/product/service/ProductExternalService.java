package com.sparta.msa.example_part_3.domain.product.service;

import com.sparta.msa.example_part_3.domain.category.entity.Category;
import com.sparta.msa.example_part_3.domain.category.repository.CategoryRepository;
import com.sparta.msa.example_part_3.domain.product.entity.Product;
import com.sparta.msa.example_part_3.domain.product.repository.ProductRepository;
import com.sparta.msa.example_part_3.global.exception.DomainException;
import com.sparta.msa.example_part_3.global.exception.DomainExceptionCode;
import com.sparta.msa.example_part_3.global.external.product.client.ExternalShopClient;
import com.sparta.msa.example_part_3.global.external.product.dto.ExternalProductResponse;
import com.sparta.msa.example_part_3.global.external.product.dto.ExternalProductResponse.ExternalResponse;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductExternalService {

  private final ExternalShopClient externalShopClient;
  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;

  @Transactional
  @Retryable(value = DomainException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000))
  public void save() {
    try {
      ExternalProductResponse responses = externalShopClient.getProducts(1, 10);
      log.info(responses.toString());

      List<ExternalResponse> contents = responses.getMessage().getContents();

      if (contents.isEmpty()) {
        throw new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT);
      }

      Category category = categoryRepository.findById(1L)
          .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

      List<Product> products = new ArrayList<>();
      for (ExternalResponse externalProduct : contents) {
        products.add(Product.builder()
            .name(externalProduct.getName())
            .description(externalProduct.getDescription())
            .stock(externalProduct.getStock())
            .price(externalProduct.getPrice())
            .category(category)
            .build());
      }
      productRepository.saveAll(products);

    } catch (Exception error) {
      throw new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT);
    }
  }

  @Transactional
  @Retryable(value = DomainException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000))
  public void saveAllExternalProducts() {
    int page = 0;
    int pageSize = 10;
    boolean lastPage = false;

    while (!lastPage) {
      ExternalProductResponse responses = externalShopClient.getProducts(page, pageSize);
      log.info("Response for page {}: {}", page, responses);

      if (responses == null || responses.getMessage() == null) {
        throw new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT);
      }

      List<ExternalProductResponse.ExternalResponse> contents = responses.getMessage()
          .getContents();

      if (contents == null || contents.isEmpty()) {
        break;
      }

      Category category = categoryRepository.findById(1L)
          .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

      List<Product> products = new ArrayList<>();
      for (ExternalProductResponse.ExternalResponse externalProduct : contents) {
        Product product = Product.builder()
            .name(externalProduct.getName())
            .description(externalProduct.getDescription())
            .stock(externalProduct.getStock())
            .price(externalProduct.getPrice())
            .category(category)
            .build();
        products.add(product);
      }
      productRepository.saveAll(products);

      ExternalProductResponse.ExternalPageable pageable = responses.getMessage().getPageable();
      if (pageable != null) {
        lastPage = pageable.isLast();
      } else {
        lastPage = contents.size() < pageSize;
      }
      page++;
    }
  }
}
