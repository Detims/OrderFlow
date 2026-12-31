package com.orderflow.orderservice.E2E;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "RUN_E2E", matches = "true")
public class OrderFlowEndToEndTest {
    
    @Test
    @DisplayName("Create an order, and verify the order is confirmed and the inventory deducts the appropriate stock")
    void confirmsOrderAndDeductStock() throws SQLException, IOException, InterruptedException, TimeoutException {
        String sku = "SKU-E2E-" + UUID.randomUUID();
        HttpClient client = HttpClient.newHttpClient();
        JsonMapper mapper = new JsonMapper();

        // Insert an SKU with 5 units into the database
        HttpRequest createInventoryRequest = HttpRequest.newBuilder(
                URI.create("http://localhost:8081/api/inventory"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(
                "{\"sku\":\"%s\",\"quantity\":5}".formatted(sku)))
            .build();
        
        HttpResponse<String> inventoryResponse = client.send(createInventoryRequest, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, inventoryResponse.statusCode(), inventoryResponse.body());

        // Send an order for 2 units
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:8082/api/orders"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(
                "{\"sku\":\"%s\",\"quantity\":2}".formatted(sku)))
            .build();
                
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode(), response.body());

        long orderId = new JsonMapper().readTree(response.body()).path("id").asLong();
        assertTrue(orderId > 0, response.body());

        // Use the orderId to get the order and assert its status is CONFRIMED
        URI orderUri = URI.create("http://localhost:8082/api/orders/" + orderId);

        HttpRequest getRequest = HttpRequest.newBuilder(orderUri)
            .GET()
            .build();

        HttpResponse<String> getResponse = client.send(getRequest, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, getResponse.statusCode(), getResponse.body());

        String orderStatus = mapper.readTree(getResponse.body()).path("status").asString();

        // Keep polling until order status is no longer pending or timeout
        for (int attempt = 0; attempt < 10 && orderStatus.equals("PENDING"); attempt++) {
            Thread.sleep(1000);
            getResponse = client.send(getRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, getResponse.statusCode(), getResponse.body());
            orderStatus = mapper.readTree(getResponse.body()).path("status").asString();
        }

        assertEquals("CONFIRMED", orderStatus, getResponse.body());

        // Query the database for the same sku to verify reservation
        HttpRequest stockRequest = HttpRequest.newBuilder(
                URI.create("http://localhost:8081/api/inventory/" + sku)).GET().build();
        
        HttpResponse<String> stockResponse = client.send(stockRequest, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, stockResponse.statusCode(), stockResponse.body());
        assertEquals(3, mapper.readTree(stockResponse.body()).path("quantity").asInt());
    }
}
