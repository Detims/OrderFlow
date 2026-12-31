package com.orderflow.orderservice.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.orderflow.orderservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.orderservice.order.OrderStatus;
import com.orderflow.orderservice.persistence.OrderEntity;
import com.orderflow.orderservice.persistence.OrderRepository;
import com.orderflow.orderservice.service.OrderService;

import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest()
public class ReservationResultConsumerIntegrationTest {
    @Autowired
    private SqsClient sqsClient;
    
    private ReservationResultConsumer consumer;

    @Autowired 
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    private String resultQueueUrl;

    @BeforeEach
    void setUpQueues() {
        // Change queue names to isolate messages from earlier test runs
        String suffix = UUID.randomUUID().toString();
        String resultQueuename = "order-results-test-" + suffix;

        resultQueueUrl = sqsClient.createQueue(builder -> builder.queueName(resultQueuename)).queueUrl();
    
        consumer = new ReservationResultConsumer(orderService, sqsClient, objectMapper, resultQueuename);
    }   

    @AfterEach
    void clearQueues() {
        sqsClient.deleteQueue(builder -> builder.queueUrl(resultQueueUrl));
    }

    @Test
    @DisplayName("Confirming a confirmed SQS result persists the CONFIRMED status")
    void checkDatabaseUpdate() {
        String sku = "SKU-TEST-" + UUID.randomUUID();
        long orderId = orderRepository.saveAndFlush(OrderEntity.create(sku, 5)).getId();

        try {
            var result = new ReservationResult(orderId, ReservationStatus.CONFIRMED);

            String body = objectMapper.writeValueAsString(result);

            sqsClient.sendMessage(builder -> builder
                .queueUrl(resultQueueUrl)
                .messageBody(body));

            consumer.processOne();

            OrderEntity updated = orderRepository.findById(orderId).orElseThrow();
            assertEquals(OrderStatus.CONFIRMED, updated.getStatus());
        } finally {
            orderRepository.deleteById(orderId);
        }
    }
}
