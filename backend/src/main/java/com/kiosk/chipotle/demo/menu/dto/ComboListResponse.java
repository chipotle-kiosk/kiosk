package com.kiosk.chipotle.demo.menu.dto;

import java.util.List;

/**
 * GET /api/menu/combos 응답 (API명세 3.1). 추천 순위 상위 6개.
 */
public record ComboListResponse(List<Combo> combos) {

    public record Combo(
            long comboId,
            String name,
            String description,
            String imageUrl,
            int displayRank,
            int price,
            boolean available,
            List<Ingredient> ingredients
    ) {
    }

    public record Ingredient(long ingredientId, String name, int stepOrder) {
    }
}
