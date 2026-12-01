package com.kiosk.chipotle.demo.menu.custom;

import com.kiosk.chipotle.demo.global.error.Violation;

import java.util.List;

/**
 * 재료 조합 검증 결과. GET /api/menu/custom/validate(API명세 3.5)의 응답 형식과 같아서 그대로 응답해도 된다.
 * 유효하지 않으면 itemName, matchedComboId는 null이고 price는 존재하는 선택 재료의 가격 합이다.
 */
public record CustomMenuResult(
        boolean valid,
        int price,
        String itemName,
        Long matchedComboId,
        List<Item> items,
        List<Violation> violations
) {

    public record Item(long ingredientId, String name, long groupId, int stepOrder, int price) {
    }
}