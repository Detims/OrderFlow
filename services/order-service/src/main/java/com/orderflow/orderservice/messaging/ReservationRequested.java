package com.orderflow.orderservice.messaging;

public record ReservationRequested(Long orderId, String sku, int quantity) {}

