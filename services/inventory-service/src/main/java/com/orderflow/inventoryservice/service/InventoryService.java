package com.orderflow.inventoryservice.service;

import java.util.List;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.orderflow.inventoryservice.exception.DuplicateSkuException;
import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.exception.InventoryNotFoundException;
import com.orderflow.inventoryservice.messaging.InventoryResponse;
import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;
import com.orderflow.inventoryservice.persistence.ReservationOutcomeEntity;
import com.orderflow.inventoryservice.persistence.ReservationOutcomeRepository;


@Service
public class InventoryService {
    private final InventoryRepository inventoryRepository;
    private final ReservationOutcomeRepository outcomeRepository;

    private boolean isSkuUniqueViolation(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation 
                    && "uk_inventory_sku".equals(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }

    public InventoryService(InventoryRepository inventoryRepository, ReservationOutcomeRepository outcomeRepository) {
        this.inventoryRepository = inventoryRepository;
        this.outcomeRepository = outcomeRepository;
    }

    public InventoryResponse createInventory(String sku, int quantity) {
        InventoryEntity entity = new InventoryEntity(sku, quantity);
        try {
            entity = inventoryRepository.saveAndFlush(new InventoryEntity(sku, quantity));

        } catch(DataIntegrityViolationException e) {
            if (isSkuUniqueViolation(e)) throw new DuplicateSkuException(sku);
            throw e;
        }
    
        return new InventoryResponse(entity.getSku(), entity.getQuantity());
    }

    public List<InventoryResponse> listInventory() {
        // Map entities to a response to only expose sku and quantity
        return inventoryRepository.findAll().stream()
            .map(entity -> new InventoryResponse(entity.getSku(), entity.getQuantity()))
            .toList();
    }

    public InventoryResponse getInventoryBySku(String sku) {
        InventoryEntity entity = inventoryRepository.findBySku(sku)
            .orElseThrow(() -> new InventoryNotFoundException(sku));

        return new InventoryResponse(entity.getSku(), entity.getQuantity());
    }

    @Transactional
    public InventoryResponse reserveStock(String sku, int quantity) {
        if (sku.isBlank()) throw new IllegalArgumentException("SKU cannot be blank.");
        if (quantity <= 0) throw new IllegalArgumentException("Requested quantity must be positive.");

        // Decrease stock through database query; should only change 1 row
        int rowsChanged = inventoryRepository.subtractStock(sku, quantity);

        InventoryEntity entity = inventoryRepository.findBySku(sku)
            .orElseThrow(() -> new InventoryNotFoundException(sku));
        
        if (rowsChanged == 1) { // Successful reservation
            return new InventoryResponse(entity.getSku(), entity.getQuantity());

        } else if (rowsChanged == 0) { // No rows changed; insufficient stock
            throw new InsufficientStockException(sku, quantity);
        
        } else { // Unexpected multiple rows changing
            throw new IllegalStateException("Multiple rows changed with unique SKU identifier.");
        }
    }

    @Transactional
    public ReservationStatus reserveForOrder(Long orderId, String sku, int quantity) {
        if (orderId == null) throw new IllegalArgumentException("Order ID cannot be null.");
        if (sku.isBlank()) throw new IllegalArgumentException("SKU cannot be blank.");
        if (quantity <= 0) throw new IllegalArgumentException("Requested quantity must be positive.");

        int rowsChanged = outcomeRepository.tryClaim(orderId);

        if (rowsChanged == 1) { // A new order is being processed
            int stockRowsChanged = inventoryRepository.subtractStock(sku, quantity);

            if (stockRowsChanged == 1) { // Stock successfully deducted
                ReservationOutcomeEntity outcomeEntity = outcomeRepository.findById(orderId).orElseThrow();
                outcomeEntity.markConfirmed();
                return outcomeEntity.getStatus();

            } else if (stockRowsChanged == 0) { // Leave as REJECTED if no rows change
                return ReservationStatus.REJECTED;

            } else { // Unexpected multiple rows changing
                throw new IllegalStateException("Multiple rows changed with unique SKU identifier.");
            }

        } else if (rowsChanged == 0) { // Skip stock update if the order ID already exists in outcomes
            ReservationOutcomeEntity entity = outcomeRepository.findById(orderId).orElseThrow();
            return entity.getStatus();

        } else { // Unexpected multiple rows changing
            throw new IllegalStateException("Multiple rows changed with unique orderId identifier.");
        }
    }
}
