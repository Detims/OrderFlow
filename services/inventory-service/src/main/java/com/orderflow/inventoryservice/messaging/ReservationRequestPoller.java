package com.orderflow.inventoryservice.messaging;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    name = "orderflow.sqs.polling-enabled",
    havingValue = "true"
)
public class ReservationRequestPoller {
    private final ReservationRequestConsumer consumer;

    public ReservationRequestPoller(ReservationRequestConsumer consumer) {
        this.consumer = consumer;
    }

    @Scheduled(fixedDelay = 1000)
    public void poll() {
        consumer.processOne();
    }
}
