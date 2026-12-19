package com.orderflow.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.orderflow.orderservice.order.Order;

@SpringBootTest
@Transactional
public class OrderServiceIntegrationTest {
    // Inject OrderService instead of mocked repository
    @Autowired
    private OrderService orderService;
    

    @Test
    public void testCreateOrder() {
        Order order = orderService.createOrder("SKU-100", 2);
        
        Order foundOrder = orderService.findOrder(order.getId());
        
        assertEquals(order.getId(), foundOrder.getId());
        assertEquals(order.getSku(), foundOrder.getSku());
        assertEquals(order.getQuantity(), foundOrder.getQuantity());
        assertEquals(order.getStatus(), foundOrder.getStatus());
    }
}
