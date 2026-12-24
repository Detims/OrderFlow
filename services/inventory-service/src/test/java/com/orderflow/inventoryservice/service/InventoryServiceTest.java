package com.orderflow.inventoryservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.exception.InventoryNotFoundException;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {
    @Mock
    private InventoryRepository repository;

    @Mock private InventoryEntity savedEntity;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void checkInvalidRequest() {
        assertThrows(IllegalArgumentException.class, () -> inventoryService.reserveStock("", 2));
    
        // Verify repository.save(...) was never called
        verify(repository, never()).save(any(InventoryEntity.class));
    }

    @Test
    void checkUnknownSku() {
        when(repository.findBySku("SKU-104")).thenReturn(Optional.empty());
        
        assertThrows(InventoryNotFoundException.class, () -> inventoryService.reserveStock("SKU-104", 2));
        
        verify(repository, never()).save(any(InventoryEntity.class));
    }

    @Test
    void checkInsufficientStock() {
        when(repository.findBySku("SKU-100")).thenReturn(Optional.of(savedEntity));
        when(savedEntity.getQuantity()).thenReturn(2);
        
        assertThrows(InsufficientStockException.class, () -> inventoryService.reserveStock("SKU-100", 5));
    
        verify(repository, never()).save(any(InventoryEntity.class));
    }

    @Test
    void checkReserveQuantity() {
        InventoryEntity entity = new InventoryEntity("SKU-100", 10);
        when(repository.findBySku("SKU-100")).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        InventoryEntity result = inventoryService.reserveStock("SKU-100", 2);

        // Verify quantity decrease occurred and entity saved
        assertEquals(8, result.getQuantity());
        verify(repository).save(entity);
    }
}
