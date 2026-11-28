package com.orderflow.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.orderflow.orderservice.order.Order;
import com.orderflow.orderservice.order.Order.OrderStatus;
import com.orderflow.orderservice.persistence.OrderEntity;
import com.orderflow.orderservice.persistence.OrderRepository;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
    @Mock 
    private OrderRepository repository;
    
    @InjectMocks 
    private OrderService orderService;

    @Test
    void checkOrderService() {
        Order order = orderService.createOrder("SKU-100", 2);
        
        verify(repository).save(any(OrderEntity.class));

        assertEquals("SKU-100", order.getSku());
        assertEquals(2, order.getQuantity());
        assertEquals(OrderStatus.PENDING, order.getStatus());
    }
}
