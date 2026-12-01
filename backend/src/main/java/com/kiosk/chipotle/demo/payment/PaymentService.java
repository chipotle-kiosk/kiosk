package com.kiosk.chipotle.demo.payment;

import com.kiosk.chipotle.demo.global.common.KstTime;
import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import com.kiosk.chipotle.demo.order.enums.OrderStatus;
import com.kiosk.chipotle.demo.payment.PaymentRepository.OrderState;
import com.kiosk.chipotle.demo.payment.dto.PaymentResponse;
import com.kiosk.chipotle.demo.payment.enums.PaymentMethod;
import com.kiosk.chipotle.demo.payment.enums.PaymentResult;
import com.kiosk.chipotle.demo.payment.mock.MockPaymentGateway;
import com.kiosk.chipotle.demo.payment.mock.MockPaymentGateway.Outcome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 결제 처리 (API명세 3.8, DB설계 5.3·5.4).
 *
 * 1. 주문 사전 확인 (없으면 404, PENDING이 아니면 409)
 * 2. 모의 결제 호출 — DB 트랜잭션 밖
 * 3. 결과 반영 트랜잭션: 주문 행 잠금 → PENDING 재확인 → payment 기록 → 승인이면 주문번호 부여·PAID
 * 4. 커밋한 뒤 결과에 따라 201 / 402 / 503
 *
 * 거절·결과 불명확은 예외가 아니라 결과 값으로 기록·커밋하고, 커밋이 끝난 뒤에 오류 응답으로 바꾼다.
 * 트랜잭션 안에서 예외로 던지면 롤백되어 payment 기록이 사라지기 때문이다.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private static final int MAX_DAILY_ORDER_NO = 999;
    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_BACKOFF_MS = 50;

    private final PaymentRepository paymentRepository;
    private final MockPaymentGateway gateway;
    private final TransactionTemplate transactionTemplate;

    public PaymentService(PaymentRepository paymentRepository, MockPaymentGateway gateway,
                          TransactionTemplate transactionTemplate) {
        this.paymentRepository = paymentRepository;
        this.gateway = gateway;
        this.transactionTemplate = transactionTemplate;
    }

    /** 트랜잭션 안에서 기록한 결과. 커밋 후 응답을 만드는 데 쓴다. */
    private record Recorded(long paymentId, long orderId, String orderType, String orderStatus, String orderNo,
                            PaymentResult result, String declineReason, int amount, LocalDateTime attemptedAt) {
    }

    public PaymentResponse.Approved pay(long orderId, PaymentMethod method) {
        // 1. 사전 확인 (잠금 없음)
        OrderState order = paymentRepository.findOrder(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        requirePending(order);

        // 2. 모의 결제 — 트랜잭션 밖. 결과를 받지 못하면(예외) UNKNOWN
        PaymentResult result;
        String declineReason = null;
        try {
            Outcome outcome = gateway.approve(order.totalAmount(), method);
            result = outcome.approved() ? PaymentResult.APPROVED : PaymentResult.DECLINED;
            declineReason = outcome.declineReason();
        } catch (RuntimeException e) {
            log.warn("모의 결제 결과를 받지 못함 orderId={}: {}", orderId, e.getMessage());
            result = PaymentResult.UNKNOWN;
        }

        // 3. 결과 반영 트랜잭션 (중복 키·데드락이면 DB 트랜잭션만 재시도, 모의 결제는 다시 부르지 않음)
        Recorded recorded = recordWithRetry(orderId, method, result, declineReason);

        // 4. 커밋 후 응답
        return switch (recorded.result()) {
            case APPROVED -> new PaymentResponse.Approved(recorded.paymentId(), recorded.orderId(),
                    recorded.orderNo(), recorded.orderType(), recorded.orderStatus(), method.name(),
                    recorded.amount(), recorded.result().name(), KstTime.format(recorded.attemptedAt()));
            case DECLINED -> throw new BusinessException(ErrorCode.PAYMENT_DECLINED,
                    new PaymentResponse.Declined(recorded.paymentId(), recorded.orderId(),
                            recorded.orderStatus(), recorded.result().name(), recorded.declineReason()));
            case UNKNOWN -> throw new BusinessException(ErrorCode.PAYMENT_RESULT_UNKNOWN,
                    new PaymentResponse.Unknown(recorded.paymentId(), recorded.orderId(),
                            recorded.orderStatus(), recorded.result().name()));
        };
    }

    private Recorded recordWithRetry(long orderId, PaymentMethod method, PaymentResult result,
                                     String declineReason) {
        for (int attempt = 1; ; attempt++) {
            try {
                return transactionTemplate.execute(status -> record(orderId, method, result, declineReason));
            } catch (DuplicateKeyException | PessimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
                log.warn("결제 반영 재시도 {}/{} orderId={}: {}", attempt, MAX_ATTEMPTS, orderId,
                        e.getClass().getSimpleName());
                sleep(RETRY_BACKOFF_MS * attempt);
            }
        }
    }

    // 트랜잭션 안에서 실행된다
    private Recorded record(long orderId, PaymentMethod method, PaymentResult result, String declineReason) {
        // 주문 행 잠금과 PENDING 확인은 payment INSERT보다 먼저 (DB설계 5.4의 3)
        OrderState locked = paymentRepository.lockOrder(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        requirePending(locked);

        LocalDateTime attemptedAt = LocalDateTime.now(KstTime.ZONE).truncatedTo(ChronoUnit.SECONDS);
        long paymentId = paymentRepository.insertPayment(orderId, method, locked.totalAmount(), result,
                declineReason, attemptedAt);

        if (result != PaymentResult.APPROVED) {
            return new Recorded(paymentId, orderId, locked.orderType(), locked.status(), null,
                    result, declineReason, locked.totalAmount(), attemptedAt);
        }

        // 승인: 승인일 기준 다음 주문번호 부여, PAID, order_date 갱신 (DB설계 5.3)
        LocalDate approvalDate = attemptedAt.toLocalDate();
        String orderNo = nextOrderNo(paymentRepository.findMaxOrderNoForUpdate(approvalDate));
        int updated = paymentRepository.markPaid(orderId, orderNo, approvalDate);
        if (updated != 1) {
            throw new IllegalStateException("주문 상태 갱신 실패 orderId=" + orderId);
        }
        return new Recorded(paymentId, orderId, locked.orderType(), OrderStatus.PAID.name(), orderNo,
                result, null, locked.totalAmount(), attemptedAt);
    }

    private static void requirePending(OrderState order) {
        if (!OrderStatus.PENDING.name().equals(order.status())) {
            throw new BusinessException(ErrorCode.ORDER_NOT_PAYABLE,
                    new PaymentResponse.NotPayable(order.orderId(), order.status()));
        }
    }

    /** "A023" → "A024", 없으면 "A001". 하루 999건 초과는 서버 오류 (DB설계 6.3의 7) */
    static String nextOrderNo(String maxOrderNo) {
        int next = maxOrderNo == null ? 1 : Integer.parseInt(maxOrderNo.substring(1)) + 1;
        if (next > MAX_DAILY_ORDER_NO) {
            throw new IllegalStateException("하루 주문번호 999건 초과");
        }
        return String.format("A%03d", next);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
