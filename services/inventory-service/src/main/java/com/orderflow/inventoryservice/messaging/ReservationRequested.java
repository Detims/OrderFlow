package com.orderflow.inventoryservice.messaging;

public record ReservationRequested(Long orderId, String sku, int quantity) {}
