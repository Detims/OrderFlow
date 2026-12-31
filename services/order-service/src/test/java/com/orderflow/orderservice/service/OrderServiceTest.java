package com.orderflow.orderservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.orderflow.orderservice.exception.OrderNotFoundException;
import com.orderflow.orderservice.messaging.OrderResponse;
import com.orderflow.orderservice.messaging.ReservationRequestPublisher;
import com.orderflow.orderservice.messaging.ReservationRequested;
import com.orderflow.orderservice.order.OrderStatus;
import com.orderflow.orderservice.persistence.OrderEntity;
import com.orderflow.orderservice.persistence.OrderRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("Mock tests for OrderService")
public class OrderServiceTest {
    @Mock 
    private OrderRepository repository;
    
    @Mock
    private OrderEntity savedEntity;

    @Mock
    private ReservationRequestPublisher reservationRequestPublisher;
    
    @InjectMocks 
    private OrderService orderService;

    @Captor 
    ArgumentCaptor<OrderEntity> orderCaptor;

    @Test
    @DisplayName("Saves a new order, publishes reservation request, and returns pending order")
    void checkOrderService() {
        long orderId = 42L;
        String sku = "SKU-100";
        int quantity = 2;

        // Stub that returns saved entity when save is called
        when(repository.save(any(OrderEntity.class))).thenReturn(savedEntity);
        when(savedEntity.getId()).thenReturn(orderId);
        when(savedEntity.getSku()).thenReturn(sku);
        when(savedEntity.getQuantity()).thenReturn(quantity);
        when(savedEntity.getStatus()).thenReturn(OrderStatus.PENDING);

        OrderResponse order = orderService.createOrder(sku, quantity);
        
        verify(repository).save(any(OrderEntity.class));
        // check the exact record handed to publisher
        verify(reservationRequestPublisher).publish(new ReservationRequested(orderId, sku, quantity));

        assertEquals(orderId, order.id());
        assertEquals(sku, order.sku());
        assertEquals(quantity, order.quantity());
        assertEquals(OrderStatus.PENDING, order.status());
    }

    @Test 
    @DisplayName("Rejects blank SKU before saving order")
    void checkInvalidOrder() {
        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder("", 2));

        // Verify repository.save(...) was never called
        verify(repository, never()).save(any(OrderEntity.class));
    }

    @Test 
    @DisplayName("Passes requested SKU and quantity and PENDING status to repository")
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
    @DisplayName("Throws OrderNotFoundException for unknown order ID")
    void retrieveNonExistentOrder() {
        assertThrows(OrderNotFoundException.class, () -> orderService.findOrder((long) -1));
    }

    @Test
    @DisplayName("Returns stored order details of an existing ID")
    void retrieveOrder() {
        when(repository.findById(42L)).thenReturn(Optional.of(savedEntity));
        when(savedEntity.getId()).thenReturn(42L);
        when(savedEntity.getSku()).thenReturn("SKU-100");
        when(savedEntity.getQuantity()).thenReturn(2);
        when(savedEntity.getStatus()).thenReturn(OrderStatus.PENDING);

        OrderResponse order = orderService.findOrder(42L);

        assertEquals(42L, order.id());
        assertEquals("SKU-100", order.sku());
        assertEquals(2, order.quantity());
        assertEquals(OrderStatus.PENDING, order.status());
    }

    @Test
    @DisplayName("A confirmed order cannot be changed to a rejected one")
    void checkConfirmedOrderDoesNotChangeWhenRejecting() {
        long orderId = 42L;
        OrderEntity entity = OrderEntity.create("SKU-100", 2);
        entity.setStatus(OrderStatus.CONFIRMED);

        when(repository.findById(orderId)).thenReturn(Optional.of(entity));

        orderService.applyReservationResult(orderId, OrderStatus.REJECTED);

        assertEquals(OrderStatus.CONFIRMED, entity.getStatus());
    }
}
