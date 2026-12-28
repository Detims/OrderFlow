package com.orderflow.orderservice.E2E;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "RUN_E2E", matches = "true")
public class OrderFlowEndToEndTest {
    
    @Test
    void confirmsOrderAndDeductStock() throws SQLException, IOException, InterruptedException, TimeoutException {
        String sku = "SKU-E2E-" + UUID.randomUUID();
        String inventoryUrl = "jdbc:postgresql://localhost:5434/inventory";
        String user = "orderflow";
        String password = "local-dev-only";
        HttpClient client = HttpClient.newHttpClient();
        JsonMapper mapper = new JsonMapper();

        // Insert an SKU with 5 units into the database
        var createInventoryRequest = HttpRequest.newBuilder(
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

        var getResponse = client.send(getRequest, HttpResponse.BodyHandlers.ofString());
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
        try(Connection con = DriverManager.getConnection(inventoryUrl, user, password);
            PreparedStatement ps = con.prepareStatement(
                "SELECT quantity FROM public.inventory WHERE sku = ?")) {
            
            ps.setString(1, sku);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next(), "Expected an inventory for " + sku);
                assertEquals(3, rs.getInt("quantity"));
            }
        }
    }
}
