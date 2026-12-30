package com.orderflow.inventoryservice.persistence;

import com.orderflow.inventoryservice.exception.InsufficientStockException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "inventory",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_inventory_sku",
        columnNames = "sku"
    ) 
)
public class InventoryEntity {
    
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String sku;
    @Column(nullable = false) private int quantity;

    // JPA requires a no-argument constructor to create entities
    protected InventoryEntity() {}

    public InventoryEntity(String sku, int quantity) {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("SKU should not be null nor blank.");
        }
        
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative.");
        }
        
        this.sku = sku;
        this.quantity = quantity;
    }

    public Long getId() {
        return this.id;
    }

    public String getSku() {
        return this.sku;
    }

    public int getQuantity() {
        return this.quantity;
    }

    public void decreaseQuantity(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Requested quantity should be positive.");
        if (this.quantity < quantity) throw new InsufficientStockException(this.sku, quantity);

        this.quantity -= quantity;
    }
}
