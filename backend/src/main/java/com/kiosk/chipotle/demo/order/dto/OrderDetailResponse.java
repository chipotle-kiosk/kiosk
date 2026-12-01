package com.kiosk.chipotle.demo.order.dto;

import java.util.List;

/**
 * GET /api/orders/{orderId} 응답 (API명세 3.9).
 * lastPayment는 가장 늦은 결제 시도이며 시도가 없으면 null이다.
 */
public record OrderDetailResponse(
        long orderId,
        String orderNo,
        String orderType,
        String status,
        int totalAmount,
        List<Item> items,
        LastPayment lastPayment
) {

    public record Item(
            long orderItemId,
            String itemType,
            String itemName,
            int quantity,
            int unitPrice,
            int subtotal
    ) {
    }

    public record LastPayment(long paymentId, String method, int amount, String result, String attemptedAt) {
    }
}