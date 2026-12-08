package com.ecommerce.order.presentation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiTest {

    @Autowired
    MockMvc mockMvc;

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
