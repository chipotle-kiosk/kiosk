package com.kiosk.chipotle.demo.order.dto;

import java.util.List;

/**
 * POST /api/orders 응답 (API명세 3.7). orderNo는 결제 승인 때 부여하므로 null이다.
 */
public record CreateOrderResponse(
        long orderId,
        String orderNo,
        String orderType,
        String status,
        Member member,
        List<Item> items,
        int totalAmount,
        String createdAt
) {

    public record Member(String maskedMemberNo, String nickname) {
    }

    public record Item(
            long orderItemId,
            String itemType,
            String itemName,
            Long sideMenuId,
            int quantity,
            int unitPrice,
            int subtotal,
            List<Ingredient> ingredients
    ) {
    }

    public record Ingredient(long ingredientId, String name, int stepOrder, int price) {
    }
}