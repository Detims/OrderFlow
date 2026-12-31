package com.orderflow.orderservice.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.orderflow.orderservice.order.OrderStatus;

@DisplayName("OrderEntity Tests")
public class OrderEntityTest {
    
    @Test
    @DisplayName("New valid OrderEntity should have PENDING status")
    void orderPending() {
        OrderEntity entity = OrderEntity.create("1", 1);
        
        assertEquals(OrderStatus.PENDING, entity.getStatus());
    }

    @Test
    @DisplayName("Changing an OrderEntity's status should change it to the new status")
    void orderConfirm() {
        OrderEntity entity = OrderEntity.create("1", 1);
        entity.setStatus(OrderStatus.CONFIRMED);

        assertEquals(OrderStatus.CONFIRMED, entity.getStatus());
    }

    @Test
    @DisplayName("OrderEntity should reject a blank SKU")
    void blankSku() {
        assertThrows(IllegalArgumentException.class , () -> OrderEntity.create("        ", 1));
    }

    @Test
    @DisplayName("OrderEntity should reject a quantity of 0")
    void zeroQuantity() {
        assertThrows(IllegalArgumentException.class, () -> OrderEntity.create("1", 0));
    }

    @Test
    @DisplayName("OrderEntity should reject a negative quantity")
    void negativeQuantity() {
        assertThrows(IllegalArgumentException.class, () -> OrderEntity.create("1", -1));
    }
}
