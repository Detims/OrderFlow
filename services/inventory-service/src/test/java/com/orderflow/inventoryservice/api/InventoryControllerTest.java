package com.orderflow.inventoryservice.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.orderflow.inventoryservice.exception.DuplicateSkuException;
import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.exception.InventoryNotFoundException;
import com.orderflow.inventoryservice.messaging.InventoryResponse;
import com.orderflow.inventoryservice.service.InventoryService;

@WebMvcTest(InventoryController.class)
public class InventoryControllerTest {
    @Autowired
    private MockMvc mockMvc;

    // Inject mock service to focus on request handling 
    @MockitoBean
    private InventoryService inventoryService;

    @Test
    void testDuplicateSku() throws Exception{
        String initialRequest = """
                {
                    "sku": "SKU-100",
                    "quantity": 2
                }
                    """;
        
        String duplicateRequest = """
                {
                    "sku": "SKU-100",
                    "quantity": 99
                }
                    """;

        when(inventoryService.createInventory("SKU-100", 2))
        .thenReturn(new InventoryResponse("SKU-100", 2));
        when(inventoryService.createInventory("SKU-100", 99))
            .thenThrow(new DuplicateSkuException("SKU-100"));

        mockMvc.perform(post("/api/inventory")
                .contentType(MediaType.APPLICATION_JSON)
                .content(initialRequest))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sku").value("SKU-100"))
            .andExpect(jsonPath("$.quantity").value(2));
        
        // Send another request with the same SKU
        mockMvc.perform(post("/api/inventory")
                .contentType(MediaType.APPLICATION_JSON)
                .content(duplicateRequest))
            .andExpect(status().isConflict());
    }

    @Test
    void testAddMissingQuantity() throws Exception {
        String request = """
                {
                    "sku": "SKU-100",
                }
                    """;
        
        mockMvc.perform(post("/api/inventory")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isBadRequest());
        
        verifyNoInteractions(inventoryService);
    }

    @Test
    void testSearchMissingSku() throws Exception {
        when(inventoryService.getInventoryBySku("MISSING")).thenThrow(new InventoryNotFoundException("MISSING"));

        mockMvc.perform(get("/api/inventory/MISSING")).andExpect(status().isNotFound());
    }

    @Test
    void testSuccessfulReservation() throws Exception {
        String request = """
                {
                    "sku": "SKU-100",
                    "quantity": 2
                }
                    """;
        
        // Mock returns inventory that remains
        InventoryResponse expectedInventory = new InventoryResponse("SKU-100", 5);
        
        when(inventoryService.reserveStock("SKU-100", 2)).thenReturn(expectedInventory);

        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sku").value("SKU-100"))
            .andExpect(jsonPath("$.quantity").value(5));
    }

    @Test
    void testUnknownSku() throws Exception {
        String request = """
                {
                    "sku": "SKU-104",
                    "quantity": 2
                }
                    """;
        
        when(inventoryService.reserveStock("SKU-104", 2)).thenThrow(new InventoryNotFoundException("SKU-104"));

        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isNotFound());
    }

    @Test
    void testInsufficientStock() throws Exception {
        String request = """
                {
                    "sku": "SKU-100",
                    "quantity": 2
                }
                    """;

        when(inventoryService.reserveStock("SKU-100", 2)).thenThrow(new InsufficientStockException("SKU-100", 2));

        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
            .andExpect(status().isConflict());
    }
}
