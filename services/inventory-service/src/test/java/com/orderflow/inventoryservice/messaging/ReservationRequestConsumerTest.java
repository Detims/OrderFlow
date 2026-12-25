package com.orderflow.inventoryservice.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.orderflow.inventoryservice.exception.InsufficientStockException;
import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.inventoryservice.service.InventoryService;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlResponse;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
public class ReservationRequestConsumerTest {
    @Mock
    private SqsClient sqsClient;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private ReservationResultPublisher publisher;

    private ReservationRequestConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new ReservationRequestConsumer(sqsClient, new JsonMapper(), inventoryService, publisher, "order-requests");
    }

    @Test
    void checkReceiveOne() {
        // Build a real SQS Message
        String queueUrl = "http://localhost:4566/000000000000/order-requests";
        Message message = Message.builder()
            .body("""
            {"orderId":23,"sku":"SKU-100","quantity":2}
            """)
            .build();

        // Stub queueURL lookup
        when(sqsClient.getQueueUrl(
                ArgumentMatchers.<Consumer<GetQueueUrlRequest.Builder>>any()))
            .thenReturn(GetQueueUrlResponse.builder().queueUrl(queueUrl).build());

        // Tell mocked SqsClient to return Message inside ReceiveMessageResponse
        when(sqsClient.receiveMessage(
                ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any()))
            .thenReturn(ReceiveMessageResponse.builder().messages(message).build());
        
        ReservationRequested result = consumer.receiveOne().orElseThrow();

        assertEquals(new ReservationRequested(23L, "SKU-100", 2), result);
    }

    @Test
    void testHandleReservationRequest() {
        ReservationRequested request = new ReservationRequested(42L, "SKU-100", 2);

        ReservationResult result = consumer.handle(request);

        assertEquals(new ReservationResult(42L, ReservationStatus.CONFIRMED), result);
    }

    @Test
    void testHandleReservationRequestWithInsufficientStock() {
        when(inventoryService.reserveStock("SKU-100", 2))
            .thenThrow(new InsufficientStockException("SKU-100", 2));
    
        ReservationResult result = consumer.handle(new ReservationRequested(42L, "SKU-100", 2));

        assertEquals(new ReservationResult(42L, ReservationStatus.REJECTED), result);
    }

    @Test
    void testProcessOne() {
        // Build a real SQS Message
        String queueUrl = "http://localhost:4566/000000000000/order-requests";
        Message message = Message.builder()
            .body("""
            {"orderId":23,"sku":"SKU-100","quantity":2}
            """)
            .build();

        // Stub queueURL lookup
        when(sqsClient.getQueueUrl(
                ArgumentMatchers.<Consumer<GetQueueUrlRequest.Builder>>any()))
            .thenReturn(GetQueueUrlResponse.builder().queueUrl(queueUrl).build());

        // Tell mocked SqsClient to return Message inside ReceiveMessageResponse
        when(sqsClient.receiveMessage(
                ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any()))
            .thenReturn(ReceiveMessageResponse.builder().messages(message).build());

        consumer.processOne();

        verify(publisher).publish(new ReservationResult(23L, ReservationStatus.CONFIRMED));
    }
}
