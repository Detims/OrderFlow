package com.orderflow.inventoryservice.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationOutcomeRepository extends JpaRepository<ReservationOutcomeEntity, Long> {
    
    @Modifying
    @Query(value = """
        INSERT INTO reservation_outcomes (order_id, status)
        VALUES (:orderId, 'REJECTED')
        ON CONFLICT (order_id) DO NOTHING
        """, nativeQuery = true)
    int tryClaim(@Param("orderId") Long orderId);
}
