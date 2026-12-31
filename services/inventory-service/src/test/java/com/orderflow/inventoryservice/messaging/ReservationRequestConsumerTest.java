package com.orderflow.inventoryservice.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.inventoryservice.service.InventoryService;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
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

    @Captor
    private ArgumentCaptor<Consumer<DeleteMessageRequest.Builder>> deleteCaptor;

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

        // Tell mocked SqsClient to return Message inside ReceiveMessageResponse
        when(sqsClient.receiveMessage(
                ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any()))
            .thenReturn(ReceiveMessageResponse.builder().messages(message).build());
        
        Message result = consumer.receiveOne(queueUrl).orElseThrow();

        assertEquals(message, result);
    }

    @Test
    void testHandleReservationRequest() {
        when(inventoryService.reserveForOrder(42L, "SKU-100", 2)).thenReturn(ReservationStatus.CONFIRMED);

        ReservationResult result = consumer.handle(new ReservationRequested(42L, "SKU-100", 2));

        assertEquals(new ReservationResult(42L, ReservationStatus.CONFIRMED), result);
    }

    @Test
    void testHandleReservationRequestWithInsufficientStock() {
        when(inventoryService.reserveForOrder(42L, "SKU-100", 2)).thenReturn(ReservationStatus.REJECTED);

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
            .receiptHandle("test-receipt")
            .build();

        // Stub queueURL lookup
        when(sqsClient.getQueueUrl(
                ArgumentMatchers.<Consumer<GetQueueUrlRequest.Builder>>any()))
            .thenReturn(GetQueueUrlResponse.builder().queueUrl(queueUrl).build());

        // Tell mocked SqsClient to return Message inside ReceiveMessageResponse
        when(sqsClient.receiveMessage(
                ArgumentMatchers.<Consumer<ReceiveMessageRequest.Builder>>any()))
            .thenReturn(ReceiveMessageResponse.builder().messages(message).build());

        when(inventoryService.reserveForOrder(23L, "SKU-100", 2)).thenReturn(ReservationStatus.CONFIRMED);

        consumer.processOne();

        // Verify the publisher runs before deleteMessage
        InOrder ordered = inOrder(publisher, sqsClient);

        ordered.verify(publisher).publish(new ReservationResult(23L, ReservationStatus.CONFIRMED));
        ordered.verify(sqsClient).deleteMessage(deleteCaptor.capture()); 
        
        // Verify the delete uses "test-receipt" and correct queue URL
        var builder = DeleteMessageRequest.builder();
        deleteCaptor.getValue().accept(builder);
        DeleteMessageRequest request = builder.build();

        assertEquals(queueUrl, request.queueUrl());
        assertEquals("test-receipt", request.receiptHandle());
    }
}
