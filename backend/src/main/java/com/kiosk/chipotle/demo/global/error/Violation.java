package com.kiosk.chipotle.demo.global.error;

/**
 * API명세 4.2 위반 항목. 재료 검증의 violations와 오류 응답의 details가 같은 형식이다.
 * 값이 없는 필드는 null로 응답에 포함된다.
 */
public record Violation(
        String code,
        String message,
        Integer itemIndex,
        Long groupId,
        Long ingredientId,
        Long sideMenuId,
        Integer min,
        Integer max,
        Integer selected
) {

    public Violation withItemIndex(int index) {
        return new Violation(code, message, index, groupId, ingredientId, sideMenuId, min, max, selected);
    }

    public static Violation ingredientCount(long groupId, String groupName, int min, int max, int selected) {
        String message;
        if (min == max) {
            message = Josa.topic(groupName) + " " + min + "개를 선택해야 해요.";
        } else if (selected < min) {
            message = Josa.topic(groupName) + " 최소 " + min + "개를 선택해야 해요.";
        } else {
            message = Josa.topic(groupName) + " 최대 " + max + "개까지 선택할 수 있어요.";
        }
        return new Violation("INGREDIENT_COUNT_VIOLATION", message, null, groupId, null, null, min, max, selected);
    }

    public static Violation ingredientUnavailable(long ingredientId, String name) {
        return new Violation("INGREDIENT_UNAVAILABLE", Josa.topic(name) + " 품절이에요.",
                null, null, ingredientId, null, null, null, null);
    }

    public static Violation ingredientNotFound(long ingredientId) {
        return new Violation("INGREDIENT_NOT_FOUND", "없는 재료예요.",
                null, null, ingredientId, null, null, null, null);
    }

    public static Violation ingredientDuplicated(long ingredientId) {
        return new Violation("INGREDIENT_DUPLICATED", "같은 재료를 두 번 선택할 수 없어요.",
                null, null, ingredientId, null, null, null, null);
    }

    public static Violation sideMenuNotFound(long sideMenuId) {
        return new Violation("SIDE_MENU_NOT_FOUND", "없는 사이드·음료예요.",
                null, null, null, sideMenuId, null, null, null);
    }

    public static Violation sideMenuUnavailable(long sideMenuId, String name) {
        return new Violation("SIDE_MENU_UNAVAILABLE", Josa.topic(name) + " 품절이에요.",
                null, null, null, sideMenuId, null, null, null);
    }

    public static Violation quantityOutOfRange() {
        return new Violation("QUANTITY_OUT_OF_RANGE", "수량은 1~10개까지 선택할 수 있어요.",
                null, null, null, null, null, null, null);
    }

    public static Violation memberNotFound() {
        return new Violation("MEMBER_NOT_FOUND", "멤버십 번호를 찾을 수 없어요.",
                null, null, null, null, null, null, null);
    }

    /** 받침 유무에 따라 "은/는"을 붙인다. */
    static final class Josa {
        private Josa() {
        }

        static String topic(String word) {
            if (word == null || word.isEmpty()) {
                return word;
            }
            char last = word.charAt(word.length() - 1);
            if (last < 0xAC00 || last > 0xD7A3) {
                return word + "은(는)";
            }
            return word + (((last - 0xAC00) % 28 == 0) ? "는" : "은");
        }
    }
}