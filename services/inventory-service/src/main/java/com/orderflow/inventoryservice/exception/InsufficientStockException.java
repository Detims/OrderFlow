package com.orderflow.inventoryservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String sku, int quantity) {
        super("Insufficient stock for inventory with SKU " + sku + " and quantity " + quantity + ".");
    }
}
