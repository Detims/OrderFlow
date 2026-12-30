package com.orderflow.orderservice.messaging;

public record ReservationResult(Long orderId, ReservationStatus status) {
    public enum ReservationStatus {
        CONFIRMED,
        REJECTED
    }
}
