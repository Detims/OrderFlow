package com.orderflow.orderservice.messaging;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.orderflow.orderservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.orderservice.order.Order.OrderStatus;
import com.orderflow.orderservice.service.OrderService;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import tools.jackson.databind.ObjectMapper;

@Component
public class ReservationResultConsumer {
    private OrderService orderService;
    private SqsClient sqsClient;
    private ObjectMapper objectMapper;
    private String resultQueueName;

    public ReservationResultConsumer(
            OrderService orderService, 
            SqsClient sqsClient, 
            ObjectMapper objectMapper,
            @Value("${orderflow.sqs.result-queue}") String resultQueueName) {
        this.orderService = orderService;
        this.sqsClient = sqsClient;
        this.objectMapper = objectMapper;
        this.resultQueueName = resultQueueName;
    }

    public void handle(ReservationResult result) {
        // Translate ReservationStatus into OrderStatus
        Map<ReservationStatus, OrderStatus> statusMap = new HashMap<>();
        statusMap.put(ReservationStatus.CONFIRMED, OrderStatus.CONFIRMED);
        statusMap.put(ReservationStatus.REJECTED, OrderStatus.REJECTED);

        OrderStatus newStatus = statusMap.get(result.status());

        orderService.applyReservationResult(result.orderId(), newStatus);
    }

    public void processOne() {
        // Poll order-results for at most one message
        String queueURL = sqsClient.getQueueUrl(builder -> builder
            .queueName(resultQueueName)).queueUrl();

        var response = sqsClient.receiveMessage(builder -> builder
            .queueUrl(queueURL)
            .maxNumberOfMessages(1)
            .waitTimeSeconds(5));
        
        if (response.messages().isEmpty()) return;

        Message message = response.messages().get(0);

        ReservationResult result = objectMapper.readValue(message.body(), ReservationResult.class);
        
        handle(result);
        
        // After handle is successful, delete SQS message with receipt handle
        sqsClient.deleteMessage(builder -> builder
            .queueUrl(queueURL)
            .receiptHandle(message.receiptHandle()));
    }
}
