package com.orderflow.orderservice.service;

import com.orderflow.orderservice.messaging.OrderResponse;
import com.orderflow.orderservice.messaging.ReservationRequestPublisher;
import com.orderflow.orderservice.messaging.ReservationRequested;

import org.springframework.stereotype.Service;

import com.orderflow.orderservice.exception.OrderNotFoundException;
import com.orderflow.orderservice.order.OrderStatus;
import com.orderflow.orderservice.persistence.OrderEntity;
import com.orderflow.orderservice.persistence.OrderRepository;

import jakarta.transaction.Transactional;

@Service 
public class OrderService {
    private final ReservationRequestPublisher reservationRequestPublisher;
    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository, ReservationRequestPublisher reservationRequestPublisher) {
        this.orderRepository = orderRepository;
        this.reservationRequestPublisher = reservationRequestPublisher;
    }

    public OrderResponse createOrder(String sku, int quantity) {
        // Save, publish, and return a new order
        OrderEntity saved = orderRepository.save(OrderEntity.create(sku, quantity));

        reservationRequestPublisher.publish(
            new ReservationRequested(saved.getId(), saved.getSku(), saved.getQuantity())
        );

        return new OrderResponse(
            saved.getId(), saved.getSku(), saved.getQuantity(), saved.getStatus()
        );
    }

    public OrderResponse findOrder(Long id) {
        OrderEntity entity = orderRepository.findById(id)
            .orElseThrow(() -> new OrderNotFoundException(id));

        return new OrderResponse(entity.getId(), entity.getSku(), entity.getQuantity(), entity.getStatus());
    }

    @Transactional
    public void applyReservationResult(Long orderId, OrderStatus newStatus) {
        if (newStatus != OrderStatus.CONFIRMED && newStatus != OrderStatus.REJECTED) {
            throw new IllegalArgumentException("New status should either be CONFIRMED or REJECTED.");
        }

        OrderEntity entity = orderRepository.findById(orderId)
            .orElseThrow(() -> new OrderNotFoundException(orderId));
                
        // Only update entity if status is PENDING
        if (entity.getStatus() != OrderStatus.PENDING) return;

        entity.setStatus(newStatus);
    }
}
