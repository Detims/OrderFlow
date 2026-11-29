package com.orderflow.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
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
    
    @Mock
    private OrderEntity savedEntity;
    
    @InjectMocks 
    private OrderService orderService;

    @Captor 
    ArgumentCaptor<OrderEntity> orderCaptor;

    @Test
    void checkOrderService() {
        // Stub that returns saved entity when save is called
        when(repository.save(any(OrderEntity.class))).thenReturn(savedEntity);
        Order order = orderService.createOrder("SKU-100", 2);
        
        verify(repository).save(any(OrderEntity.class));

        assertEquals("SKU-100", order.getSku());
        assertEquals(2, order.getQuantity());
        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test 
    void checkInvalidOrder() {
        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder("", 2));

        // Verify repository.save(...) was never called
        verify(repository, never()).save(any(OrderEntity.class));
    }

    @Test 
    void checkOrderDetailsSaved() {
        when(repository.save(any(OrderEntity.class))).thenReturn(savedEntity);
        orderService.createOrder("SKU-100", 2);
        
        // Capture and inspect the argument passed to repository.save
        verify(repository).save(orderCaptor.capture());
        OrderEntity value = orderCaptor.getValue();
        assertEquals("SKU-100", value.getSku());
        assertEquals(2, value.getQuantity());
        assertEquals(OrderStatus.PENDING, value.getStatus());
    }

    @Test 
    void checkOrderIdExists() {
        when(repository.save(any(OrderEntity.class))).thenReturn(savedEntity);
        when(savedEntity.getId()).thenReturn(42L);

        Order order = orderService.createOrder("SKU-100", 2);

        assertEquals(42L, order.getId());
    }
}
