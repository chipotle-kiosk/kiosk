package com.kiosk.chipotle.demo.global.error;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final Object errorData;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
        this.errorData = null;
    }

    public BusinessException(ErrorCode errorCode, String customMessage) {
        super(customMessage);
        this.errorCode = errorCode;
        this.errorData = null;
    }

    public BusinessException(ErrorCode errorCode, Object errorData) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
        this.errorData = errorData;
    }

    public BusinessException(ErrorCode errorCode, String customMessage, Object errorData) {
        super(customMessage);
        this.errorCode = errorCode;
        this.errorData = errorData;
    }
}
