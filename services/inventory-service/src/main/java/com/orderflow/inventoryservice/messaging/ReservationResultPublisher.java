package com.orderflow.inventoryservice.messaging;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.ObjectMapper;

@Component
public class ReservationResultPublisher {
    private SqsClient sqsClient;
    private ObjectMapper objectMapper;
    private String resultQueueName;

    public ReservationResultPublisher(SqsClient sqsClient, ObjectMapper objectMapper, @Value("${orderflow.sqs.result-queue}") String resultQueueName) {
        this.sqsClient = sqsClient;
        this.objectMapper = objectMapper;
        this.resultQueueName = resultQueueName;
    }

    public void publish(ReservationResult result) {
        // Send a reservation result message through SQS
        String json = objectMapper.writeValueAsString(result);
        String queueURL = sqsClient.getQueueUrl(builder -> builder.queueName(resultQueueName)).queueUrl(); // Resolve queue name order-results to a URL
        sqsClient.sendMessage(builder -> builder
            .queueUrl(queueURL)
            .messageBody(json));
    }
}
