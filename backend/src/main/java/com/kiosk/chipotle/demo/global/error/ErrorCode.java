package com.kiosk.chipotle.demo.global.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "INVALID_INPUT_VALUE", "잘못된 요청 파라미터입니다.", false),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "잘못된 요청입니다.", false),
    INVALID_QUANTITY(HttpStatus.BAD_REQUEST, "INVALID_QUANTITY", "수량은 1에서 10 사이여야 합니다.", false),
    INVALID_MEMBER_NO_FORMAT(HttpStatus.BAD_REQUEST, "INVALID_MEMBER_NO_FORMAT", "멤버십 번호는 8자리 숫자여야 합니다.", true),
    STAFF_UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "STAFF_UNAUTHORIZED", "유효하지 않은 직원 인증 토큰입니다.", false),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "요청한 리소스를 찾을 수 없습니다.", false),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "일치하는 멤버십 번호가 없습니다.", true),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "존재하지 않는 주문번호입니다.", false),
    INVALID_ORDER_STATUS_TRANSITION(HttpStatus.CONFLICT, "INVALID_ORDER_STATUS_TRANSITION", "허용되지 않는 주문 상태 변경입니다.", false),
    ORDER_VALIDATION_FAILED(HttpStatus.valueOf(422), "ORDER_VALIDATION_FAILED", "주문 검증에 실패했습니다.", false),
    SOLD_OUT_INGREDIENT(HttpStatus.valueOf(422), "SOLD_OUT_INGREDIENT", "품절된 재료가 포함되어 있습니다.", false),
    INVALID_INGREDIENT_SELECTION(HttpStatus.valueOf(422), "INVALID_INGREDIENT_SELECTION", "재료 선택 개수 규칙을 위반했습니다.", false),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "서버 내부 오류가 발생했습니다.", true);

    private final HttpStatus status;
    private final String code;
    private final String defaultMessage;
    private final boolean retryable;
}