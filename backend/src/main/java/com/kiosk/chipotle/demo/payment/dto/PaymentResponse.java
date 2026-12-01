package com.kiosk.chipotle.demo.payment.dto;

/**
 * 결제 응답 (API명세 3.8).
 * - Approved: 201 응답 본문
 * - Declined, Unknown: 402, 503 오류 응답의 error.data
 * - NotPayable: 409 오류 응답의 error.data
 */
public final class PaymentResponse {

    private PaymentResponse() {
    }

    public record Approved(
            long paymentId,
            long orderId,
            String orderNo,
            String orderType,
            String orderStatus,
            String method,
            int amount,
            String result,
            String attemptedAt
    ) {
    }

    public record Declined(long paymentId, long orderId, String orderStatus, String result, String declineReason) {
    }

    public record Unknown(long paymentId, long orderId, String orderStatus, String result) {
    }

    public record NotPayable(long orderId, String orderStatus) {
    }
}
