package com.kiosk.chipotle.demo.domain.order.entity;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    PREPARING,
    READY,
    COMPLETED,
    CANCELED;

    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PAID -> next == PREPARING;
            case PREPARING -> next == READY;
            case READY -> next == COMPLETED;
            default -> false;
        };
    }
}