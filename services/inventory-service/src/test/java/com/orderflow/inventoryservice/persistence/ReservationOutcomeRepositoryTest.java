package com.orderflow.inventoryservice.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.orderflow.inventoryservice.messaging.ReservationResult.ReservationStatus;

@SpringBootTest
@Transactional
public class ReservationOutcomeRepositoryTest {
    @Autowired
    private ReservationOutcomeRepository repository;

    @Test
    void testReservationOutcomeEntity() {
        ReservationOutcomeEntity entity = new ReservationOutcomeEntity(42L, ReservationStatus.CONFIRMED);
    
        repository.saveAndFlush(entity);

        ReservationOutcomeEntity found = repository.findById(42L).orElseThrow();

        assertEquals(ReservationStatus.CONFIRMED, found.getStatus());
    }

    @Test
    void testTryClaim() {
        Long orderId = 67L;

        assertEquals(1, repository.tryClaim(orderId));
        assertEquals(0, repository.tryClaim(orderId));
    }
}
