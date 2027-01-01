package com.orderflow.orderservice.messaging;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.ObjectMapper;

@Component
public class ReservationRequestPublisher {
    private SqsClient sqsClient;
    private ObjectMapper objectMapper;
    private String requestQueueName;

    public ReservationRequestPublisher(SqsClient sqsClient, ObjectMapper objectMapper, @Value("${orderflow.sqs.request-queue}") String requestQueueName) {
        this.sqsClient = sqsClient;
        this.objectMapper = objectMapper;
        this.requestQueueName = requestQueueName;
    }

    public void publish(ReservationRequested request) {
        // Send a request for reservation through SQS 
        String json = objectMapper.writeValueAsString(request);
        String queueURL = sqsClient.getQueueUrl(builder -> builder.queueName(requestQueueName)).queueUrl(); // Resolve queue name order-requests to a URL
        sqsClient.sendMessage(builder -> builder
            .queueUrl(queueURL)
            .messageBody(json));
    }
}
