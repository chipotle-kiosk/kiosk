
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

@Component
public class StaffAuthInterceptor implements HandlerInterceptor {

    private static final String HEADER_NAME = "X-Staff-Token";
    private static final String BEARER_PREFIX = "Bearer ";

    @Value("${staff.api-key}")
    private String staffApiKey;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String header = request.getHeader(HEADER_NAME);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new BusinessException(ErrorCode.STAFF_UNAUTHORIZED);
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        boolean isValid = MessageDigest.isEqual(
                token.getBytes(StandardCharsets.UTF_8),
                staffApiKey.getBytes(StandardCharsets.UTF_8)
        );

        if (!isValid) {
            throw new BusinessException(ErrorCode.STAFF_UNAUTHORIZED);
        }
        return true;
    }
}