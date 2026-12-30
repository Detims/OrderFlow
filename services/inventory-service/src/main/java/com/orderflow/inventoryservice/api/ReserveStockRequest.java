package com.orderflow.inventoryservice.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record ReserveStockRequest(@NotBlank String sku, @Positive int quantity) {}
