package com.kiosk.chipotle.demo.global.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    private final boolean success;
    private final String code;
    private final String message;
    private final String timestamp;
    private final T data;
    private final ErrorBody error;

    @Getter
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorBody {
        private final String code;
        private final String message;
        private final boolean retryable;
        private final Object details;
        private final Object data;
    }

    private static String now() {
        return OffsetDateTime.now(ZoneId.of("Asia/Seoul"))
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .code("SUCCESS")
                .message(message)
                .timestamp(now())
                .data(data)
                .build();
    }

    public static <T> ApiResponse<T> fail(String code, String message, boolean retryable, Object details, Object data) {
        return ApiResponse.<T>builder()
                .success(false)
                .timestamp(now())
                .error(ErrorBody.builder()
                        .code(code)
                        .message(message)
                        .retryable(retryable)
                        .details(details)
                        .data(data)
                        .build())
                .build();
    }
}
