package com.orderflow.orderservice.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.orderflow.orderservice.messaging.ReservationResult.ReservationStatus;
import com.orderflow.orderservice.order.OrderStatus;
import com.orderflow.orderservice.persistence.OrderEntity;
import com.orderflow.orderservice.persistence.OrderRepository;
import com.orderflow.orderservice.service.OrderService;

import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
public class ReservationResultConsumerTest {
    @Mock
    private OrderRepository repository;

    @Mock
    private ReservationRequestPublisher publisher;

    @Mock
    private SqsClient sqsClient;

    @InjectMocks
    private OrderService orderService;

    private ReservationResultConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new ReservationResultConsumer(orderService, sqsClient, new JsonMapper(), "order-results");
    }

    @Test
    @DisplayName("A confirmed reservation result moves a pending order to CONFIRMED")
    void testConsumerHandle() {
        long orderId = 42L;
        OrderEntity entity = OrderEntity.create("SKU-100", 2);
        ReservationResult result = new ReservationResult(orderId, ReservationStatus.CONFIRMED);

        when(repository.findById(orderId)).thenReturn(Optional.of(entity));

        consumer.handle(result);

        assertEquals(OrderStatus.CONFIRMED, entity.getStatus());
    }
}
