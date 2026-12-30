package com.orderflow.inventoryservice.messaging;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateInventoryRequest(
    @NotBlank String sku,
    @NotNull @PositiveOrZero Integer quantity
) {}
