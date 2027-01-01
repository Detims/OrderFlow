package com.orderflow.inventoryservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.exception.InventoryNotFoundException;
import com.orderflow.inventoryservice.messaging.InventoryResponse;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {
    @Mock
    private InventoryRepository repository;

    @Mock 
    private InventoryEntity savedEntity;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void checkInvalidRequest() {
        assertThrows(IllegalArgumentException.class, () -> inventoryService.reserveStock("", 2));

        // Check if validation happened before repository call
        verifyNoInteractions(repository);
    }

    @Test
    void checkUnknownSku() {
        when(repository.subtractStock("SKU-104", 2)).thenReturn(0);
        when(repository.findBySku("SKU-104")).thenReturn(Optional.empty());
        
        assertThrows(InventoryNotFoundException.class, () -> inventoryService.reserveStock("SKU-104", 2));
    }

    @Test
    void checkInsufficientStock() {
        when(repository.subtractStock("SKU-100", 5)).thenReturn(0);
        when(repository.findBySku("SKU-100")).thenReturn(Optional.of(savedEntity));
        
        assertThrows(InsufficientStockException.class, () -> inventoryService.reserveStock("SKU-100", 5));
    }

    @Test
    void checkReserveQuantity() {
        String sku = "SKU-INT-100";
        InventoryEntity entity = new InventoryEntity(sku, 8); // Return entity with remaining quantity
        
        when(repository.subtractStock(sku, 2)).thenReturn(1);
        when(repository.findBySku(sku)).thenReturn(Optional.of(entity));

        InventoryResponse response = inventoryService.reserveStock(sku, 2);

        assertEquals(8, response.quantity());
    }
}
