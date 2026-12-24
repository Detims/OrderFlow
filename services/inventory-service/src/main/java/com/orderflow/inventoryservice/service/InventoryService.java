package com.orderflow.inventoryservice.service;

import org.springframework.stereotype.Service;

import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.exception.InventoryNotFoundException;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;

import jakarta.transaction.Transactional;

@Service
public class InventoryService {
    private final InventoryRepository inventoryRepository;

    public InventoryService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional
    public InventoryEntity reserveStock(String sku, int quantity) {
        if (sku.isBlank()) throw new IllegalArgumentException("SKU cannot be blank.");
        if (quantity <= 0) throw new IllegalArgumentException("Requested quantity must be positive.");

        // Run a query in the database
        int rowsChanged = inventoryRepository.subtractStock(sku, quantity);

        InventoryEntity entity = inventoryRepository.findBySku(sku)
            .orElseThrow(() -> new InventoryNotFoundException(sku));
        
        if (rowsChanged == 1) { // Successful reservation
            return entity;

        } else if (rowsChanged == 0) { // No rows changed; insufficient stock
            throw new InsufficientStockException(sku, quantity);
        
        } else { // Unexpected multiple rows changing
            throw new IllegalStateException("Multiple rows changed with unique SKU identifier.");
        }
    }
}
