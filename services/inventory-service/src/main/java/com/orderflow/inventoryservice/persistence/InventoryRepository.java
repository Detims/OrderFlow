package com.orderflow.inventoryservice.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface InventoryRepository extends JpaRepository<InventoryEntity, Long> {
    Optional<InventoryEntity> findBySku(String sku);

    // Modifying allows update query and returns number of rows changed
    @Modifying
    @Query("""
        UPDATE InventoryEntity i 
        SET i.quantity = i.quantity - :quantity
        WHERE i.sku = :sku
            AND i.quantity >= :quantity 
        """)
    int subtractStock(@Param("sku") String sku, @Param("quantity") int quantity);
}