package com.orderflow.orderservice.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.orderflow.orderservice.exception.OrderNotFoundException;
import com.orderflow.orderservice.messaging.OrderResponse;
import com.orderflow.orderservice.order.OrderStatus;
import com.orderflow.orderservice.service.OrderService;

@WebMvcTest(OrderController.class)
class OrderControllerTest {
    @Autowired 
    private MockMvc mockMvc;

    // Inject a mock service instead of importing real service (it has a dependency not in test context)
    @MockitoBean 
    private OrderService orderService;
    
    @Test 
    @DisplayName("GET /api/health returns 200 and running message")
    void testGetHealth() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("order-service is running."));
    }

    @Test
    @DisplayName("POST /api/orders returns 201 with pending order")
    void testPostOrder() throws Exception {
        String request = """
                {
                    "sku": "SKU-100",
                    "quantity": 2
                }
                    """;

        // Stub that tells what the mock should return for the call
        OrderResponse expectedOrder = new OrderResponse(42L, "SKU-100", 2, OrderStatus.PENDING);
    
        when(orderService.createOrder("SKU-100", 2))
            .thenReturn(expectedOrder);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sku").value("SKU-100"))
            .andExpect(jsonPath("$.quantity").value(2))
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.id").value("42"));
    }

    @Test 
    @DisplayName("API should respond with status code 400 when sending a blank SKU")
    void testPostOrderBlankSku() throws Exception {
        String request = """
                {
                    "sku": "",
                    "quantity": 2
                }
                    """;
        
        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API should respond with status code 400 when sending a quantity of zero")
    void testPostOrderZeroQuantity() throws Exception {
        String request = """
                {
                    "sku": "SKU-100",
                    "quantity": 0
                }
                    """;
        
        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isBadRequest());
    }
    
    @Test
    @DisplayName("GET /api/orders/{id} returns 200 with requested order")
    void testGetOrder() throws Exception {

        // Stub mock service to return order with sample ID
        OrderResponse expectedOrder = new OrderResponse(42L, "SKU-100", 2, OrderStatus.PENDING);

        when(orderService.findOrder(42L))
            .thenReturn(expectedOrder);

        mockMvc.perform(get("/api/orders/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SKU-100"))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.id").value("42"));
    }

    @Test
    @DisplayName("Verify status code 404 when searching for a nonexistent order")
    void testGetNonExistentOrder() throws Exception {
        when(orderService.findOrder(42L))
            .thenThrow(new OrderNotFoundException(42L));

        mockMvc.perform(get("/api/orders/42"))
                .andExpect(status().isNotFound());
    }
}