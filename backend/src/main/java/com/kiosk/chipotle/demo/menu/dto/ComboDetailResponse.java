package com.kiosk.chipotle.demo.menu.dto;

import java.util.List;

/**
 * GET /api/menu/combos/{comboId} 응답 (API명세 3.2).
 */
public record ComboDetailResponse(
        long comboId,
        String name,
        String description,
        String imageUrl,
        int displayRank,
        int price,
        boolean available,
        List<Long> unavailableIngredientIds,
        List<Ingredient> ingredients
) {

    public record Ingredient(
            long ingredientId,
            String name,
            long groupId,
            String groupName,
            int stepOrder,
            int price,
            boolean available
    ) {
    }
}
