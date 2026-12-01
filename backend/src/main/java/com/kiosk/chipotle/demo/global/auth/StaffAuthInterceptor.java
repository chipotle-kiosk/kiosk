package com.kiosk.chipotle.demo.global.auth;

import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 직원 인증 (API명세 1.3). /api/staff/** 요청에만 적용한다 (WebConfig).
 * - 헤더 X-Staff-Key 값이 환경변수 STAFF_API_KEY(staff.api-key)와 같아야 한다.
 * - 없거나 다르면 401 STAFF_AUTH_FAILED. 키 값은 로그에 남기지 않는다.
 */
@Component
public class StaffAuthInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Staff-Key";

    private final byte[] staffKey;

    public StaffAuthInterceptor(@Value("${staff.api-key}") String staffKey) {
        if (staffKey == null || staffKey.isBlank()) {
            throw new IllegalStateException("STAFF_API_KEY 환경변수가 설정되지 않았습니다.");
        }
        this.staffKey = staffKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // CORS 사전 요청(OPTIONS)은 헤더 없이 오므로 통과시킨다
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String given = request.getHeader(HEADER);
        // 길이가 달라도 비교 시간이 같도록 MessageDigest.isEqual 사용
        if (given == null || !MessageDigest.isEqual(given.getBytes(StandardCharsets.UTF_8), staffKey)) {
            throw new BusinessException(ErrorCode.STAFF_AUTH_FAILED);
        }
        return true;
    }
}
