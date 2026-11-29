package com.orderflow.orderservice.service;

import org.springframework.stereotype.Service;

import com.orderflow.orderservice.order.Order;
import com.orderflow.orderservice.persistence.OrderEntity;
import com.orderflow.orderservice.persistence.OrderRepository;

@Service 
public class OrderService {
    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public Order createOrder(String sku, int quantity) {
        Order order = new Order(sku, quantity);
        OrderEntity entity = new OrderEntity(order.getSku(), order.getQuantity(), order.getStatus());

        entity = orderRepository.save(entity);
        order.setId(entity.getId());

        return order;
    }
}
