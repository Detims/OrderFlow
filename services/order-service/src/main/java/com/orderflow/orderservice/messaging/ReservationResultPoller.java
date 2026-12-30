package com.orderflow.orderservice.messaging;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    name = "orderflow.sqs.polling-enabled",
    havingValue = "true"
)
public class ReservationResultPoller {
    private final ReservationResultConsumer consumer;

    public ReservationResultPoller(ReservationResultConsumer consumer) {
        this.consumer = consumer;
    }

    @Scheduled(fixedDelay = 1000)
    public void poll() {
        consumer.processOne();
    }
}
