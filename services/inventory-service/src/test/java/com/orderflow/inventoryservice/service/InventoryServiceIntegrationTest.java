package com.orderflow.inventoryservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
public class InventoryServiceIntegrationTest {
    // Inject actual InventoryService
    @Autowired
    private InventoryService inventoryService;

    // Inject repository
    @Autowired
    private InventoryRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void testReserveQuantity() {
        InventoryEntity entity = repository.save(
            new InventoryEntity("SKU-INT-100", 10)
        );
        
        inventoryService.reserveStock(entity.getSku(), 2);

        entityManager.flush(); // send pending changes to PostgreSQL
        entityManager.clear(); // discard cached entities from test context

        InventoryEntity stockEntity = repository.findBySku("SKU-INT-100").orElseThrow();

        assertEquals("SKU-INT-100", stockEntity.getSku());
        assertEquals(8, stockEntity.getQuantity());
    }

    @Test
    void testInsufficientStock() {
        InventoryEntity entity = repository.save(
            new InventoryEntity("SKU-INT-100", 2)
        );

        assertThrows(InsufficientStockException.class, () -> inventoryService.reserveStock(entity.getSku(), 5));
    }
}
