package com.orderflow.inventoryservice.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
public class InventoryRepositoryTest {
    @Autowired
    private InventoryRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    class reservationThread extends Thread {
        private String sku;
        private int quantity;
        private int result;
        private RuntimeException failure;
        
        public reservationThread(String sku, int quantity) {
            this.sku = sku;
            this.quantity = quantity;
        }

        @Override
        public void run() {
            try {
                this.result = transactionTemplate.execute(status -> repository.subtractStock(sku, quantity));
            } catch (RuntimeException err) {
                this.failure = err;
            }
        }

        public int getRowsChanged() {
            return this.result;
        }

        public RuntimeException getException() {
            return this.failure;
        }
    }

    @Test
    void testInventoryEntity() {
        InventoryEntity entity = new InventoryEntity("SKU-100", 2);

        InventoryEntity saved = repository.save(entity);
        Long id = saved.getId();

        InventoryEntity found = repository.findById(id).orElseThrow();

        assertEquals("SKU-100", found.getSku());
        assertEquals(2, found.getQuantity());
    }

    @Test
    void testInsufficientStock() {
        String sku = "SKU-INT-104";
        repository.saveAndFlush(new InventoryEntity(sku, 2));

        int rowsChanged = repository.subtractStock(sku, 5);
        
        entityManager.clear();
        InventoryEntity reloaded = repository.findBySku(sku).orElseThrow();
        
        assertEquals(0, rowsChanged); // Verify no rows changed
        assertEquals(2, reloaded.getQuantity()); // Check row before transaction rolls back
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // Allows saveAndFlush to commit in its own repo transaction
    @DisplayName("Run two threads to reserve stock and check that only one thread is successful due to stock being insufficient after one transaction")
    void testCompetingReservations() throws InterruptedException {
        String sku = "SKU-INT-100";
        Long seedId = repository.saveAndFlush(new InventoryEntity(sku, 5)).getId();

        reservationThread t1 = new reservationThread(sku, 4);
        reservationThread t2 = new reservationThread(sku, 4);

        try {
            t1.start();
            t2.start();

            t1.join();
            t2.join();

            int first = t1.getRowsChanged();
            int second = t2.getRowsChanged();
            
            // Verify one passes and one fails
            assertEquals(0, Math.min(first, second));
            assertEquals(1, Math.max(first, second));
            
            // Insufficient stock should only come back as 0 rows changed, InventoryService would give custom exceptions
            assertEquals(null, t1.getException());
            assertEquals(null, t2.getException());
        } finally {
            repository.deleteById(seedId);
        }
    }
}
