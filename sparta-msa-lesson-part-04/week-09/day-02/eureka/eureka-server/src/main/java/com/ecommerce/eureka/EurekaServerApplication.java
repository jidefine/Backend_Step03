package com.ecommerce.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * 서비스 레지스트리(Service Registry).
 * 각 마이크로서비스가 "나는 product-api 이고 172.18.0.5:8082 에 있다"고 등록하면,
 * 다른 서비스는 IP 대신 서비스 이름(product-api)으로 위치를 조회한다.
 */
@EnableEurekaServer
@SpringBootApplication
public class EurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
