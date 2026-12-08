package com.ecommerce.order.infrastructure.config;

import org.springframework.boot.autoconfigure.web.client.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class LoadBalancedRestClientConfig {

    /**
     * @LoadBalanced: 이 Builder 로 만든 RestClient 는 URL 의 호스트(product-api)를 "서비스 이름"으로 해석한다.
     *   http://product-api/api/products/1
     *     → Spring Cloud LoadBalancer 가 Eureka 에서 product-api 인스턴스 목록을 조회
     *     → 라운드로빈으로 하나를 골라 http://172.18.0.5:8082/api/products/1 로 바꿔 호출
     *
     * RestClientBuilderConfigurer 로 Spring Boot 기본 설정(Observation 등)을 적용해야
     * 서비스 간 호출에도 traceparent 헤더가 실려 Zipkin 에서 하나의 Trace 로 이어진다.
     */
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(3));   // 장애 서비스에 스레드가 무한정 묶이지 않도록
        return configurer.configure(RestClient.builder()).requestFactory(requestFactory);
    }
}
