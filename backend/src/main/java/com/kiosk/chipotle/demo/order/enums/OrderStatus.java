package com.kiosk.chipotle.demo.order.enums;

/** 주문 상태. PENDING → PAID → COOKING → READY → PICKED_UP 순서만 허용 (API명세 6.2) */
public enum OrderStatus {
    PENDING,
    PAID,
    COOKING,
    READY,
    PICKED_UP
}