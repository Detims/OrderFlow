package com.orderflow.orderservice.service;

import com.orderflow.orderservice.messaging.ReservationRequestPublisher;
import com.orderflow.orderservice.messaging.ReservationRequested;

import org.springframework.stereotype.Service;

import com.orderflow.orderservice.exception.OrderNotFoundException;
import com.orderflow.orderservice.order.Order;
import com.orderflow.orderservice.order.Order.OrderStatus;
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

    public Order createOrder(String sku, int quantity) {
        Order order = new Order(sku, quantity);
        OrderEntity entity = new OrderEntity(order.getSku(), order.getQuantity(), order.getStatus());

        entity = orderRepository.save(entity);
        order.setId(entity.getId());

        reservationRequestPublisher.publish(new ReservationRequested(order.getId(), order.getSku(), order.getQuantity()));

        return order;
    }

    public Order findOrder(Long id) {
        OrderEntity entity = orderRepository.findById(id)
            .orElseThrow(() -> new OrderNotFoundException(id));

        Order order = new Order(entity.getSku(), entity.getQuantity());
        order.setId(entity.getId());

        OrderStatus status = entity.getStatus();
        if (status == OrderStatus.CONFIRMED) 
            order.confirm();
        else if (status == OrderStatus.REJECTED)
            order.reject();

        return order;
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
