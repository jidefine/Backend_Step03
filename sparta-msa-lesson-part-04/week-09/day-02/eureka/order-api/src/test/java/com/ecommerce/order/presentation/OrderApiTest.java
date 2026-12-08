package com.ecommerce.order.presentation;

import com.ecommerce.order.application.port.ProductCatalog;
import com.ecommerce.order.application.port.ProductCatalog.ProductInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 원격 상품 서비스(포트)는 Mock 으로 대체한다. 포트/어댑터 구조 덕분에 Eureka 없이도 테스트할 수 있다. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class OrderApiTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ProductCatalog productCatalog;

    @BeforeEach
    void setUp() {
        given(productCatalog.findById(anyLong())).willReturn(Optional.empty());
        given(productCatalog.findById(1L)).willReturn(Optional.of(new ProductInfo(1L, "커피 쿠폰", BigDecimal.valueOf(5_000))));
        given(productCatalog.findById(2L)).willReturn(Optional.of(new ProductInfo(2L, "텀블러", BigDecimal.valueOf(25_000))));
    }

    private static final String PLACE_ORDER = """
            {
              "userId": 1,
              "lines": [ { "productId": 2, "quantity": 1 }, { "productId": 1, "quantity": 2 } ],
              "shippingAddress": { "zipCode": "06236", "address1": "서울시 강남구 테헤란로 1", "address2": "10층" }
            }
            """;

    @Test
    void placeCompleteAndRejectCancel() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(PLACE_ORDER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.shippingFee").value(0))
                .andExpect(jsonPath("$.totalAmount").value(35000));

        mockMvc.perform(post("/api/orders/1/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(post("/api/orders/1/cancel").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"변심\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownProductIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(PLACE_ORDER.replace("\"productId\": 2", "\"productId\": 999")))
                .andExpect(status().isBadRequest());
    }
}
