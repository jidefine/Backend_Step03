package com.sparta.msa.example_part_3.global.external.payment.client;

import com.sparta.msa.example_part_3.domain.outbox.dto.PaymentRequestPayload;
import com.sparta.msa.example_part_3.global.config.OpenFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(
    name = "payment",
    url = "${external.payment.url}",
    configuration = OpenFeignConfig.class
)
public interface PaymentClient {

  @PostMapping("/payments")
  void requestPayment(@RequestHeader("Idempotency-Key") String idempotencyKey,
      @RequestBody PaymentRequestPayload payload);
}
