package com.orderflow.inventoryservice.persistence;

import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservation_outcomes")
public class ReservationOutcomeEntity {
    @Id 
    @Column(name = "order_id")
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;
    
    // JPA requires a no-argument constructor to create entities
    protected ReservationOutcomeEntity() {}

    public ReservationOutcomeEntity(Long orderId, ReservationStatus status) {
        this.orderId = orderId;
        this.status = status;
    }

    public ReservationStatus getStatus() {
        return this.status;
    }

    public void markConfirmed() {
        this.status = ReservationStatus.CONFIRMED;
    }
}
