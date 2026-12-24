package com.orderflow.inventoryservice.service;

import org.springframework.stereotype.Service;

import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.exception.InventoryNotFoundException;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;

@Service
public class InventoryService {
    private final InventoryRepository inventoryRepository;

    public InventoryService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    public InventoryEntity reserveStock(String sku, int quantity) {
        if (sku.isBlank()) throw new IllegalArgumentException("SKU cannot be blank.");
        if (quantity <= 0) throw new IllegalArgumentException("Requested quantity must be positive.");

        InventoryEntity entity = inventoryRepository.findBySku(sku)
            .orElseThrow(() -> new InventoryNotFoundException(sku));
        
        if (entity.getQuantity() < quantity) throw new InsufficientStockException(sku, quantity);
        
        entity.decreaseQuantity(quantity);

        entity = inventoryRepository.save(entity);

        return entity;
    }
}
