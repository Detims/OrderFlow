package com.orderflow.inventoryservice.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
public class InventoryRepositoryTest {
    @Autowired
    private InventoryRepository repository;

    @Test
    void testInventoryEntity() {
        InventoryEntity entity = new InventoryEntity("SKU-100", 2);

        InventoryEntity saved = repository.save(entity);
        Long id = saved.getId();

        InventoryEntity found = repository.findById(id).orElseThrow();

        assertEquals("SKU-100", found.getSku());
        assertEquals(2, found.getQuantity());
    }
}
