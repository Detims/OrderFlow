package com.orderflow.orderservice.service;

import org.springframework.stereotype.Service;

import com.orderflow.orderservice.exception.OrderNotFoundException;
import com.orderflow.orderservice.order.Order;
import com.orderflow.orderservice.order.Order.OrderStatus;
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
}
