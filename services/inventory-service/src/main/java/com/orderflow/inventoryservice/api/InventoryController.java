package com.orderflow.inventoryservice.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.orderflow.inventoryservice.messaging.CreateInventoryRequest;
import com.orderflow.inventoryservice.messaging.InventoryResponse;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.service.InventoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/health")
    public String health() {
        return "inventory-service is running.";
    }

    @GetMapping("/inventory")
    public List<InventoryResponse> getInventory() {
        return inventoryService.listInventory();
    }
    
    @GetMapping("/inventory/{sku}")
    public InventoryResponse getInventoryBySku(@PathVariable String sku) {
        return inventoryService.getInventoryBySku(sku);
    }
    

    @PostMapping("/inventory")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryEntity createInventory(@Valid @RequestBody CreateInventoryRequest request) {
        return inventoryService.createInventory(request.sku(), request.quantity());
    }
    
    @PostMapping("/reserve")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryEntity reserve(@Valid @RequestBody ReserveStockRequest request) {
        return inventoryService.reserveStock(request.sku(), request.quantity());
    }
}
