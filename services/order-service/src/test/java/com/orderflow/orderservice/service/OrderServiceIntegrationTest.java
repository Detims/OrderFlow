package com.orderflow.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.orderflow.orderservice.messaging.OrderResponse;

@SpringBootTest
@Transactional
public class OrderServiceIntegrationTest {
    // Inject actual OrderService instead of mocked repository
    @Autowired
    private OrderService orderService;

    @Test
    @DisplayName("Create an order, then search for it")
    void testCreateOrder() {
        OrderResponse order = orderService.createOrder("SKU-100", 2);
        
        OrderResponse foundOrder = orderService.findOrder(order.id());
        
        assertEquals(order.id(), foundOrder.id());
        assertEquals(order.sku(), foundOrder.sku());
        assertEquals(order.quantity(), foundOrder.quantity());
        assertEquals(order.status(), foundOrder.status());
    }
}
