package com.orderflow.inventoryservice.messaging;

import com.orderflow.inventoryservice.service.InventoryService;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.exception.InventoryNotFoundException;
import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import tools.jackson.databind.ObjectMapper;

@Component
public class ReservationRequestConsumer {
    private final InventoryService inventoryService;
    private final SqsClient sqsClient;
    private final ObjectMapper objectMapper;
    private final ReservationResultPublisher publisher;
    private String requestQueueName;

    public ReservationRequestConsumer(
            SqsClient sqsClient, 
            ObjectMapper objectMapper, 
            InventoryService inventoryService, 
            ReservationResultPublisher publisher,
            @Value("${orderflow.sqs.request-queue}") String requestQueueName) {
        this.sqsClient = sqsClient;
        this.objectMapper = objectMapper;
        this.inventoryService = inventoryService;
        this.publisher = publisher;
        this.requestQueueName = requestQueueName;
    }

    public Optional<ReservationRequested> receiveOne() {
        String queueURL = sqsClient.getQueueUrl(builder -> builder.queueName(requestQueueName)).queueUrl(); // Resolve queue name order-requests to a URL
        
        var response = sqsClient.receiveMessage(builder -> builder
            .queueUrl(queueURL)
            .maxNumberOfMessages(1)
            .waitTimeSeconds(5));

        if (response.messages().isEmpty()) return Optional.empty();
        
        // Only one message is received
        Message message = response.messages().get(0);
        ReservationRequested record = objectMapper.readValue(message.body(), ReservationRequested.class);
        
        return Optional.of(record);
    }

    public ReservationResult handle(ReservationRequested request) {
        try {
            inventoryService.reserveStock(request.sku(), request.quantity());
        } catch (InventoryNotFoundException | InsufficientStockException err) {
            return new ReservationResult(request.orderId(), ReservationStatus.REJECTED);
        }

        return new ReservationResult(request.orderId(), ReservationStatus.CONFIRMED);
    }

    public void processOne() {
        Optional<ReservationRequested> record = receiveOne();

        // If the queue is empty, there is nothing to publish
        if (record.isEmpty()) return;

        ReservationResult result = handle(record.get());
        publisher.publish(result);
    }
}
