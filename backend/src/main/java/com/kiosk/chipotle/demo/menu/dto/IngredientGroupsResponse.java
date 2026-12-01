package com.kiosk.chipotle.demo.menu.dto;

import com.kiosk.chipotle.demo.menu.enums.PriceType;

import java.util.List;

/**
 * GET /api/menu/ingredient-groups 응답 (API명세 3.3). 그룹은 stepOrder 순서.
 */
public record IngredientGroupsResponse(List<Group> groups) {

    public record Group(
            long groupId,
            String name,
            int stepOrder,
            int minSelect,
            int maxSelect,
            boolean required,
            PriceType priceType,
            List<Ingredient> ingredients
    ) {
    }

    public record Ingredient(long ingredientId, String name, int price, boolean available) {
    }
}
