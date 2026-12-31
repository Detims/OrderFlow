package com.orderflow.orderservice.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.orderflow.orderservice.order.OrderStatus;

@SpringBootTest 
@Transactional 
public class OrderRepositoryTest {
    @Autowired 
    private OrderRepository repository;

    @Test 
    @DisplayName("Saves an order and finds it by the generated ID")
    void testOrderEntity() {
        OrderEntity entity = OrderEntity.create("SKU-100", 1);

        repository.save(entity);
        long id = entity.getId();

        OrderEntity found = repository.findById(id).orElseThrow();

        assertEquals("SKU-100", found.getSku());
        assertEquals(1, found.getQuantity());
        assertEquals(OrderStatus.PENDING, found.getStatus());
    }
}
