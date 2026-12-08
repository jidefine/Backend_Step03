package com.sparta.msa.example_part_3;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableRetry
@EnableAsync
@EnableScheduling
@EnableFeignClients
@SpringBootApplication
public class ExamplePart3Application {

  public static void main(String[] args) {
    SpringApplication.run(ExamplePart3Application.class, args);
  }

}
