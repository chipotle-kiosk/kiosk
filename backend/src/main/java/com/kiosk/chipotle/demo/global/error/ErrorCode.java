package com.kiosk.chipotle.demo.global.error;

/**
 * API명세 4.3 오류 코드.
 */
public enum ErrorCode {
    INVALID_REQUEST(400, "요청 형식이 올바르지 않아요.", false),
    INVALID_MEMBER_NO(400, "멤버십 번호는 8자리 숫자예요.", false),
    STAFF_AUTH_FAILED(401, "직원 인증에 실패했어요.", false),
    PAYMENT_DECLINED(402, "결제가 거절되었어요. 다시 시도하거나 이전 화면으로 돌아가 주세요.", true),
    COMBO_NOT_FOUND(404, "추천 조합을 찾을 수 없어요.", false),
    MEMBER_NOT_FOUND(404, "멤버십 번호를 찾을 수 없어요.", false),
    ORDER_NOT_FOUND(404, "주문을 찾을 수 없어요.", false),
    ORDER_NOT_PAYABLE(409, "결제할 수 없는 주문이에요. 주문 상태를 확인해 주세요.", false),
    STATUS_CONFLICT(409, "다른 직원이 먼저 상태를 변경했어요. 최신 상태를 확인해 주세요.", false),
    ORDER_VALIDATION_FAILED(422, "주문 내용을 확인해 주세요.", false),
    INVALID_STATUS_TRANSITION(422, "허용되지 않는 상태 변경이에요.", false),
    INTERNAL_ERROR(500, "일시적인 오류가 발생했어요. 잠시 후 다시 시도해 주세요.", true),
    PAYMENT_RESULT_UNKNOWN(503, "결제 결과를 확인하지 못했어요. 주문 상태를 확인한 뒤 다시 시도해 주세요.", true);

    private final int status;
    private final String defaultMessage;
    private final boolean retryable;

    ErrorCode(int status, String defaultMessage, boolean retryable) {
        this.status = status;
        this.defaultMessage = defaultMessage;
        this.retryable = retryable;
    }

    public int getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }

    public boolean isRetryable() {
        return retryable;
    }
}