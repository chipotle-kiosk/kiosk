package com.kiosk.chipotle.demo.global.error;

import java.util.List;

/**
 * 업무 규칙 오류. GlobalExceptionHandler가 API명세 4.1 형식으로 바꿔 응답한다.
 */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final List<Violation> details;
    private final Object data;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage(), List.of(), null);
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, List.of(), null);
    }

    public BusinessException(ErrorCode errorCode, List<Violation> details) {
        this(errorCode, errorCode.getDefaultMessage(), details, null);
    }

    public BusinessException(ErrorCode errorCode, Object data) {
        this(errorCode, errorCode.getDefaultMessage(), List.of(), data);
    }

    public BusinessException(ErrorCode errorCode, String message, List<Violation> details, Object data) {
        super(message);
        this.errorCode = errorCode;
        this.details = details == null ? List.of() : List.copyOf(details);
        this.data = data;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public List<Violation> getDetails() {
        return details;
    }

    public Object getData() {
        return data;
    }
}