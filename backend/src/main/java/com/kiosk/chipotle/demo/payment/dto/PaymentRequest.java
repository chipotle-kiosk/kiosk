package com.kiosk.chipotle.demo.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.kiosk.chipotle.demo.payment.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

/**
 * POST /api/orders/{orderId}/payments 요청 (API명세 3.8).
 * 금액과 카드 정보는 받지 않는다. 금액은 서버가 주문의 totalAmount를 쓴다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentRequest(@NotNull PaymentMethod method) {
}
