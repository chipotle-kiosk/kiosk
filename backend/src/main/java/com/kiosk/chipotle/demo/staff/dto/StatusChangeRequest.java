package com.kiosk.chipotle.demo.staff.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.kiosk.chipotle.demo.order.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;

/**
 * PATCH /api/staff/orders/{orderId}/status 요청 (API명세 3.12). 현재 상태(from)와 바꿀 상태(to).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StatusChangeRequest(@NotNull OrderStatus from, @NotNull OrderStatus to) {
}
