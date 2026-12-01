package com.kiosk.chipotle.demo.staff.dto;

import java.util.List;

/**
 * GET /api/staff/orders 응답 (API명세 3.10). PENDING 주문은 포함하지 않는다.
 */
public record StaffOrderListResponse(List<Order> orders) {

    public record Order(
            long orderId,
            String orderNo,
            String orderType,
            String status,
            int totalAmount,
            List<Item> items,
            String updatedAt
    ) {
    }

    public record Item(String itemName, int quantity) {
    }
}
