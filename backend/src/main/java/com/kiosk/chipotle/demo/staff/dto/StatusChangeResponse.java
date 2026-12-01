package com.kiosk.chipotle.demo.staff.dto;

/**
 * 상태 변경 응답 (API명세 3.12).
 * - StatusChangeResponse: 200 응답 본문
 * - Conflict: 409 STATUS_CONFLICT 오류 응답의 error.data
 */
public record StatusChangeResponse(long orderId, String orderNo, String status, String updatedAt) {

    public record Conflict(long orderId, String currentStatus) {
    }
}
