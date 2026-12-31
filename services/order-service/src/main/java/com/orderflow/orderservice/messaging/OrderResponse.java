package com.orderflow.orderservice.messaging;

import com.orderflow.orderservice.order.OrderStatus;

public record OrderResponse(Long id, String sku, int quantity, OrderStatus status) {}
