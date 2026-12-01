package com.kiosk.chipotle.demo.order.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.kiosk.chipotle.demo.order.enums.ItemType;
import com.kiosk.chipotle.demo.order.enums.OrderType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * POST /api/orders 요청 (API명세 3.7).
 * 가격·메뉴명은 받지 않는다. 요청에 들어와도 무시한다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateOrderRequest(
        @NotNull OrderType orderType,
        @Pattern(regexp = "^[0-9]{8}$") String memberNo,
        @NotEmpty List<@NotNull @Valid Item> items
) {

    /**
     * quantity 범위(1~10)는 업무 규칙이라 여기서 막지 않고 422로 응답한다.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @NotNull ItemType itemType,
            List<@NotNull Long> ingredientIds,
            Long sideMenuId,
            @NotNull Integer quantity
    ) {
    }
}