package com.kiosk.chipotle.demo.payment.mock;

import com.kiosk.chipotle.demo.payment.enums.PaymentMethod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 모의 결제 모듈. 실제 카드 정보는 받지 않는다.
 *
 * 규칙 (API명세 7.4의 1 제안, 팀 확정 대기):
 * - 금액이 payment.mock.decline-threshold(기본 100,000원) 이상이면 거절
 * - payment.mock.force-unknown=true면 결과를 돌려주지 못한 것처럼 예외를 던진다 (서버는 UNKNOWN으로 기록)
 * - 그 외는 승인
 */
@Component
public class MockPaymentGateway {

    public static final String LIMIT_EXCEEDED = "한도 초과(모의)";

    /** 모의 결제가 돌려준 결과. 승인이면 declineReason은 null이다. */
    public record Outcome(boolean approved, String declineReason) {

        public static Outcome approve() {
            return new Outcome(true, null);
        }

        public static Outcome decline(String reason) {
            return new Outcome(false, reason);
        }
    }

    /** 결과를 받지 못한 상황(타임아웃 등)을 흉내 내는 예외 */
    public static class NoResponseException extends RuntimeException {
        public NoResponseException(String message) {
            super(message);
        }
    }

    private final int declineThreshold;
    private final boolean forceUnknown;

    public MockPaymentGateway(
            @Value("${payment.mock.decline-threshold:100000}") int declineThreshold,
            @Value("${payment.mock.force-unknown:false}") boolean forceUnknown) {
        this.declineThreshold = declineThreshold;
        this.forceUnknown = forceUnknown;
    }

    public Outcome approve(int amount, PaymentMethod method) {
        if (forceUnknown) {
            throw new NoResponseException("모의 결제 응답 없음 (payment.mock.force-unknown=true)");
        }
        if (amount >= declineThreshold) {
            return Outcome.decline(LIMIT_EXCEEDED);
        }
        return Outcome.approve();
    }
}
