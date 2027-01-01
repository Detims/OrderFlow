package com.orderflow.inventoryservice.messaging;

import com.orderflow.inventoryservice.service.InventoryService;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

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

    public Optional<Message> receiveOne(String queueUrl) {
        var response = sqsClient.receiveMessage(builder -> builder
            .queueUrl(queueUrl)
            .maxNumberOfMessages(1)
            .waitTimeSeconds(5));
    
        return response.messages().stream().findFirst();
    }

    public ReservationResult handle(ReservationRequested request) {
        ReservationStatus status = inventoryService.reserveForOrder(request.orderId(), request.sku(), request.quantity());

        return new ReservationResult(request.orderId(), status);
    }

    public void processOne() {
        String queueUrl = sqsClient.getQueueUrl(builder -> builder.queueName(requestQueueName)).queueUrl(); // Resolve queue name order-requests to a URL
        
        Optional<Message> received = receiveOne(queueUrl);

        // If the queue is empty, there is nothing to publish
        if (received.isEmpty()) return;

        Message message = received.get();

        ReservationRequested request = objectMapper.readValue(message.body(), ReservationRequested.class);

        ReservationResult result = handle(request);

        publisher.publish(result); // Send the result to the results queue

        // After handle is successul, delete request with receipt handle
        sqsClient.deleteMessage(builder -> builder
            .queueUrl(queueUrl)
            .receiptHandle(message.receiptHandle()));
    }
}
