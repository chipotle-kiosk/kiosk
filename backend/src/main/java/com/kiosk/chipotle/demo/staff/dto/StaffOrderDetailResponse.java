package com.kiosk.chipotle.demo.staff.dto;

import java.util.List;

/**
 * GET /api/staff/orders/{orderId} 응답 (API명세 3.11). 회원 정보는 넣지 않는다.
 */
public record StaffOrderDetailResponse(
        long orderId,
        String orderNo,
        String orderType,
        String status,
        int totalAmount,
        List<Item> items,
        String createdAt,
        String updatedAt
) {

    public record Item(long orderItemId, String itemType, String itemName, int quantity, List<Ingredient> ingredients) {
    }

    public record Ingredient(String name, int stepOrder) {
    }
}
