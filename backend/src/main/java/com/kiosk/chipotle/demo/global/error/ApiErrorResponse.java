package com.kiosk.chipotle.demo.global.error;

import java.util.List;

/**
 * API명세 4.1 오류 응답 형식.
 * { "error": { "code", "message", "retryable", "details", "data" } }
 */
public record ApiErrorResponse(Body error) {

    public record Body(String code, String message, boolean retryable, List<Violation> details, Object data) {
    }

    public static ApiErrorResponse of(ErrorCode code, String message, List<Violation> details, Object data) {
        return new ApiErrorResponse(new Body(
                code.name(),
                message == null ? code.getDefaultMessage() : message,
                code.isRetryable(),
                details == null ? List.of() : details,
                data));
    }

    public static ApiErrorResponse of(ErrorCode code) {
        return of(code, null, null, null);
    }
}