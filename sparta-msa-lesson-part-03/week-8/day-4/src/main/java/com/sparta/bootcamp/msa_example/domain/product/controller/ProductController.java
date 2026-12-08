package com.sparta.bootcamp.msa_example.domain.product.controller;

import com.sparta.bootcamp.msa_example.common.response.ApiResponse;
import com.sparta.bootcamp.msa_example.domain.product.dto.ProductRequest;
import com.sparta.bootcamp.msa_example.domain.product.dto.ProductResponse;
import com.sparta.bootcamp.msa_example.domain.product.dto.ProductSearchResponse;
import com.sparta.bootcamp.msa_example.domain.product.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

  private final ProductService productService;

  @GetMapping
  public ApiResponse<List<ProductResponse>> getAll() {
    return ApiResponse.success(productService.getAll());
  }

  @GetMapping("/search")
  public ApiResponse<List<ProductSearchResponse>> search(
      @RequestParam(required = false) String name,
      @RequestParam(defaultValue = "created_at") String sort) {
    return ApiResponse.success(productService.search(name, sort));
  }

  @GetMapping("/{id}")
  public ApiResponse<ProductResponse> getById(@PathVariable Long id) {
    return ApiResponse.success(productService.getById(id));
  }

  @PostMapping
  public ApiResponse<Void> create(@Valid @RequestBody ProductRequest request) {
    productService.save(request);
    return ApiResponse.success();
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable Long id) {
    productService.delete(id);
    return ApiResponse.success();
  }

}
