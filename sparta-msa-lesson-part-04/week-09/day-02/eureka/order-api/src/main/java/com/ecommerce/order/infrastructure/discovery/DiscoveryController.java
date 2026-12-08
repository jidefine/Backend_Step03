package com.ecommerce.order.infrastructure.discovery;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 실습 관찰용: Eureka 에 등록된 인스턴스 목록과 로드밸런싱 결과를 확인한다. */
@RestController
@RequestMapping("/api/discovery")
public class DiscoveryController {

    private final DiscoveryClient discoveryClient;
    private final RestClient.Builder loadBalancedBuilder;

    public DiscoveryController(DiscoveryClient discoveryClient, @LoadBalanced RestClient.Builder loadBalancedBuilder) {
        this.discoveryClient = discoveryClient;
        this.loadBalancedBuilder = loadBalancedBuilder;
    }

    @GetMapping("/services")
    public List<String> services() {
        return discoveryClient.getServices();
    }

    @GetMapping("/services/{serviceId}")
    public List<Map<String, Object>> instances(@PathVariable String serviceId) {
        return discoveryClient.getInstances(serviceId).stream()
                .map(this::toView)
                .toList();
    }

    /** product-api 를 count 번 호출해 어떤 인스턴스가 응답했는지 모아 본다 (라운드로빈 확인) */
    @GetMapping("/load-balancing")
    public List<String> loadBalancing(@RequestParam(defaultValue = "6") int count) {
        RestClient client = loadBalancedBuilder.baseUrl("http://product-api").build();
        List<String> servedBy = new ArrayList<>();
        for (int i = 0; i < Math.min(count, 20); i++) {
            Map<?, ?> body = client.get().uri("/api/products/1").retrieve().body(Map.class);
            servedBy.add(String.valueOf(body.get("servedBy")));
        }
        return servedBy;
    }

    private Map<String, Object> toView(ServiceInstance instance) {
        return Map.of(
                "instanceId", String.valueOf(instance.getInstanceId()),
                "host", instance.getHost(),
                "port", instance.getPort(),
                "uri", instance.getUri().toString());
    }
}
