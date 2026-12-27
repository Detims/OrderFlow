package com.orderflow.inventoryservice.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.inventoryservice.persistence.InventoryEntity;
import com.orderflow.inventoryservice.persistence.InventoryRepository;
import com.orderflow.inventoryservice.persistence.ReservationOutcomeRepository;
import com.orderflow.inventoryservice.service.InventoryService;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
    "orderflow.sqs.request-queue=order-requests-test",
    "orderflow.sqs.result-queue=order-results-test"
})
public class ReservationRequestConsumerIntegrationTest {
    @Autowired
    private SqsClient sqsClient;

    @Autowired
    private ReservationRequestConsumer consumer;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired 
    private InventoryRepository inventoryRepository;

    @Autowired
    private ReservationOutcomeRepository outcomeRepository;

    @Autowired
    private InventoryService inventoryService;

    private String requestQueueUrl;
    private String resultQueueUrl;

    @BeforeEach
    void setUpQueues() {
        // Change queue names to isolate messages from earlier test runs
        String suffix = UUID.randomUUID().toString();
        String requestQueueName = "order-requests-test-" + suffix;
        String resultQueueName = "order-results-test-" + suffix;

        requestQueueUrl = sqsClient.createQueue(builder -> builder.queueName(requestQueueName)).queueUrl();
        resultQueueUrl = sqsClient.createQueue(builder -> builder.queueName(resultQueueName)).queueUrl();
        
        var publisher = new ReservationResultPublisher(sqsClient, objectMapper, resultQueueName);
        consumer = new ReservationRequestConsumer(sqsClient, objectMapper, inventoryService, publisher, requestQueueName);
    }

    @Test
    void testReceiveFromLocalStack() {
        sqsClient.sendMessage(builder -> builder
            .queueUrl(requestQueueUrl)
            .messageBody("""
                {"orderId":23,"sku":"SKU-100","quantity":2}
                """));

        Message received = consumer.receiveOne(requestQueueUrl).orElseThrow();
        ReservationRequested request = objectMapper.readValue(received.body(), ReservationRequested.class);

        assertEquals(new ReservationRequested(23L, "SKU-100", 2), request);
    }

    @Test 
    void testProcessOne() {
        // Seed an SKU with enough stock for the test
        String sku = "SKU-TEST-" + UUID.randomUUID();
        Long inventoryId = inventoryRepository.saveAndFlush(new InventoryEntity(sku, 5)).getId();

        var request = new ReservationRequested(42L, sku, 2);
    
        String body = objectMapper.writeValueAsString(request);

        sqsClient.sendMessage(builder -> builder
            .queueUrl(requestQueueUrl)
            .messageBody(body));
        
        consumer.processOne();

        Message message = sqsClient.receiveMessage(builder -> builder
                .queueUrl(resultQueueUrl)
                .waitTimeSeconds(5))
            .messages().stream().findFirst().orElseThrow();
        
        ReservationResult result = objectMapper.readValue(message.body(), ReservationResult.class);
        
        assertEquals(new ReservationResult(42L, ReservationStatus.CONFIRMED), result);
        
        // Cleanup
        inventoryRepository.deleteById(inventoryId);
        outcomeRepository.deleteById(result.orderId());
    }

    @Test
    void publisherRejectionForUnknownSku() {
        String sku = "MISSING-" + UUID.randomUUID();
        var request = new ReservationRequested(42L, sku, 2);
        
        String body = objectMapper.writeValueAsString(request);
        sqsClient.sendMessage(builder -> builder
            .queueUrl(requestQueueUrl)
            .messageBody(body));

        consumer.processOne();

        var message = sqsClient.receiveMessage(builder -> builder
                .queueUrl(resultQueueUrl)
                .waitTimeSeconds(5))
            .messages().stream().findFirst().orElseThrow();
        
        var result = objectMapper.readValue(message.body(), ReservationResult.class);
        
        assertEquals(new ReservationResult(42L, ReservationStatus.REJECTED), result);

        // Cleanup
        outcomeRepository.deleteById(result.orderId());
    }
}
