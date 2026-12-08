package com.sparta.msa.example_part_3.global.external.product.client;

import com.sparta.msa.example_part_3.global.config.OpenFeignConfig;
import com.sparta.msa.example_part_3.global.external.product.dto.ExternalProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
    name = "external-product",
    url = "${external.external-shop.url}",
    configuration = OpenFeignConfig.class
)
public interface ExternalShopClient {

  @GetMapping("/products?page={page}&size={size}")
  ExternalProductResponse getProducts(@RequestParam("page") Integer page,
      @RequestParam("size") Integer size);
}