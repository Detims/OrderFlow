package com.orderflow.orderservice.persistence;

import com.orderflow.orderservice.order.Order.OrderStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity 
@Table(name = "orders")
public class OrderEntity {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String sku;
    @Column(nullable = false) private int quantity;
    @Column(nullable = false) @Enumerated(EnumType.STRING) private OrderStatus status;

    // JPA needs this for reading rows
    protected OrderEntity() {}

    public OrderEntity(String sku, int quantity, OrderStatus status) {
        this.sku = sku;
        this.quantity = quantity;
        this.status = status;
    }

    public Long getId() {
        return this.id;
    }

    public String getSku() {
        return this.sku;
    }

    public int getQuantity() {
        return this.quantity;
    }

    public OrderStatus getStatus() {
        return this.status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}
