package com.orderflow.inventoryservice.messaging;

public record ReservationResult(Long orderId, ReservationStatus status) {
    public enum ReservationStatus {
        CONFIRMED,
        REJECTED
    }
}
