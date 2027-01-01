package com.orderflow.inventoryservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.orderflow.inventoryservice.exception.DuplicateSkuException;
import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.messaging.InventoryResponse;
import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;
import com.orderflow.inventoryservice.persistence.ReservationOutcomeRepository;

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
    private ReservationOutcomeRepository outcomeRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void testDuplicateSku() {
        String sku = "SKU-INT-100";
        int quantity = 5;
        InventoryResponse response = inventoryService.createInventory(sku, quantity);
        InventoryEntity entity = repository.findBySku(response.sku()).orElseThrow();

        try {
            assertThrows(DuplicateSkuException.class, () -> inventoryService.createInventory(entity.getSku(), 99));
            assertEquals(quantity, entity.getQuantity());

        } finally {
            repository.deleteById(entity.getId());
        } 
    }

    @Test
    void testReserveQuantity() {
        InventoryEntity entity = repository.save(
            new InventoryEntity("SKU-INT-100", 10));
        
        inventoryService.reserveStock(entity.getSku(), 2);

        entityManager.flush(); // send pending changes to PostgreSQL
        entityManager.clear(); // discard cached entities from test context

        InventoryEntity stockEntity = repository.findBySku("SKU-INT-100").orElseThrow();

        assertEquals("SKU-INT-100", stockEntity.getSku());
        assertEquals(8, stockEntity.getQuantity());
    }

    @Test
    void testInsufficientStock() {
        InventoryEntity entity = repository.saveAndFlush(
            new InventoryEntity("SKU-INT-100", 2)
        );

        assertThrows(InsufficientStockException.class, () -> inventoryService.reserveStock(entity.getSku(), 5));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void testReserveForOrder() {
        String sku = "SKU-TEST-" + UUID.randomUUID();
        long inventoryId = repository.saveAndFlush(new InventoryEntity(sku, 5)).getId();
        long orderId = Long.MAX_VALUE - 1L;
        
        try {
            // Call the service twice with the same order
            assertEquals(ReservationStatus.CONFIRMED, inventoryService.reserveForOrder(orderId, sku, 2));
            assertEquals(ReservationStatus.CONFIRMED, inventoryService.reserveForOrder(orderId, sku, 2));

            // Stock should only be reduced once
            InventoryEntity stock = repository.findById(inventoryId).orElseThrow();    
            assertEquals(3, stock.getQuantity());
        } finally {
            outcomeRepository.deleteById(orderId);
            repository.deleteById(inventoryId);
        }
    }
}
