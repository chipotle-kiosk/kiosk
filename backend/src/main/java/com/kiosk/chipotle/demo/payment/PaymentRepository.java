package com.kiosk.chipotle.demo.payment;

import com.kiosk.chipotle.demo.payment.enums.PaymentMethod;
import com.kiosk.chipotle.demo.payment.enums.PaymentResult;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 결제 처리 SQL (DB설계 5.3·5.4). 모든 SQL은 파라미터 바인딩(Prepared Statement)을 쓴다.
 */
@Repository
public class PaymentRepository {

    private final JdbcClient jdbc;

    public PaymentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record OrderState(long orderId, String orderType, String status, int totalAmount) {
    }

    /** 잠금 없이 주문 상태를 읽는다. 모의 결제 호출 전 사전 확인용. */
    public Optional<OrderState> findOrder(long orderId) {
        return jdbc.sql("""
                        SELECT order_id, order_type, status, total_amount
                        FROM orders
                        WHERE order_id = :orderId
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> new OrderState(
                        rs.getLong("order_id"), rs.getString("order_type"),
                        rs.getString("status"), rs.getInt("total_amount")))
                .optional();
    }

    /** 주문 행을 배타 잠금한다. payment INSERT보다 먼저 호출해야 한다 (DB설계 5.4의 3, 데드락 방지). */
    public Optional<OrderState> lockOrder(long orderId) {
        return jdbc.sql("""
                        SELECT order_id, order_type, status, total_amount
                        FROM orders
                        WHERE order_id = :orderId
                        FOR UPDATE
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> new OrderState(
                        rs.getLong("order_id"), rs.getString("order_type"),
                        rs.getString("status"), rs.getInt("total_amount")))
                .optional();
    }

    public long insertPayment(long orderId, PaymentMethod method, int amount, PaymentResult result,
                              String declineReason, LocalDateTime attemptedAt) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO payment
                            (order_id, method, amount, result, decline_reason, attempted_at)
                        VALUES
                            (:orderId, :method, :amount, :result, :declineReason, :attemptedAt)
                        """)
                .param("orderId", orderId)
                .param("method", method.name())
                .param("amount", amount)
                .param("result", result.name())
                .param("declineReason", declineReason, java.sql.Types.VARCHAR)
                .param("attemptedAt", attemptedAt)
                .update(keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("생성된 payment_id를 받지 못했습니다.");
        }
        return key.longValue();
    }

    /**
     * 승인일에 부여된 가장 큰 주문번호. 없으면 null. 같은 날 번호 부여를 직렬화하려고 잠근다 (DB설계 5.3의 4).
     * 그날 첫 승인이면 MAX가 NULL인데, JdbcClient의 single()은 null 결과를 오류로 보므로 COALESCE로 빈 문자열을 받는다.
     */
    public String findMaxOrderNoForUpdate(LocalDate approvalDate) {
        String maxNo = jdbc.sql("""
                        SELECT COALESCE(MAX(order_no), '') AS max_no
                        FROM orders
                        WHERE order_date = :approvalDate
                        FOR UPDATE
                        """)
                .param("approvalDate", approvalDate)
                .query((rs, n) -> rs.getString("max_no"))
                .single();
        return maxNo.isEmpty() ? null : maxNo;
    }

    /** PENDING → PAID, 주문번호 부여, order_date를 승인일로 갱신 (DB설계 5.3의 6). 영향 행 수를 돌려준다. */
    public int markPaid(long orderId, String orderNo, LocalDate approvalDate) {
        return jdbc.sql("""
                        UPDATE orders
                        SET status = 'PAID', order_no = :orderNo, order_date = :approvalDate
                        WHERE order_id = :orderId AND status = 'PENDING'
                        """)
                .param("orderNo", orderNo)
                .param("approvalDate", approvalDate)
                .param("orderId", orderId)
                .update();
    }
}
