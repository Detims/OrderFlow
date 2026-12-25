package com.orderflow.orderservice.messaging;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.ObjectMapper;

@Component
public class ReservationRequestPublisher {
    private SqsClient sqsClient;
    private ObjectMapper objectMapper;

    public ReservationRequestPublisher(SqsClient sqsClient, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.objectMapper = objectMapper;
    }

    public void publish(ReservationRequested request) {
        String json = objectMapper.writeValueAsString(request);
        String queueURL = sqsClient.getQueueUrl(builder -> builder.queueName("order-requests")).queueUrl(); // Resolve queue name order-requests to a URL
        sqsClient.sendMessage(builder -> builder
            .queueUrl(queueURL)
            .messageBody(json));
    }
}
