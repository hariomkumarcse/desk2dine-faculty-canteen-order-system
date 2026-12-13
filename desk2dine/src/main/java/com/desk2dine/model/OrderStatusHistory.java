package com.desk2dine.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Audit trail: who moved the order to which status, and when. */
@Entity
@Table(name = "order_history")
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private CanteenOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, length = 100)
    private String actor;

    @Column(length = 300)
    private String remark;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    public OrderStatusHistory() {
    }

    public OrderStatusHistory(CanteenOrder order, OrderStatus status, String actor, String remark) {
        this.order = order;
        this.status = status;
        this.actor = actor;
        this.remark = remark;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public CanteenOrder getOrder() { return order; }
    public OrderStatus getStatus() { return status; }
    public String getActor() { return actor; }
    public String getRemark() { return remark; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
