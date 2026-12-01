package com.kiosk.chipotle.demo.staff;

import com.kiosk.chipotle.demo.order.enums.OrderStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 직원용 주문 조회·상태 변경 (API명세 3.10~3.12). PENDING 주문은 직원에게 보이지 않는다 (DB설계 5.5).
 * 모든 SQL은 파라미터 바인딩(Prepared Statement)을 쓴다.
 */
@Repository
public class StaffOrderRepository {

    private final JdbcClient jdbc;

    public StaffOrderRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record OrderRow(long orderId, String orderNo, String orderType, String status, int totalAmount,
                           LocalDateTime createdAt, LocalDateTime updatedAt) {
    }

    public record ItemRow(long orderId, long orderItemId, String itemType, String itemName, int quantity) {
    }

    public record ItemIngredientRow(long orderItemId, String name, int stepOrder) {
    }

    private static final String ORDER_COLUMNS = """
            SELECT order_id, order_no, order_type, status, total_amount, created_at, updated_at
            FROM orders
            """;

    /** status, date가 null이면 조건 없음. 정렬: 승인일, 주문번호 내림차순 (API명세 3.10) */
    public List<OrderRow> findOrders(OrderStatus status, LocalDate date) {
        return jdbc.sql(ORDER_COLUMNS + """
                        WHERE status <> 'PENDING'
                          AND (:status IS NULL OR status = :status)
                          AND (:date IS NULL OR order_date = :date)
                        ORDER BY order_date DESC, order_no DESC
                        """)
                .param("status", status == null ? null : status.name(), Types.VARCHAR)
                .param("date", date, Types.DATE)
                .query((rs, n) -> mapOrder(rs))
                .list();
    }

    /** PENDING 주문은 없는 것으로 본다 */
    public Optional<OrderRow> findVisibleOrder(long orderId) {
        return jdbc.sql(ORDER_COLUMNS + """
                        WHERE order_id = :orderId AND status <> 'PENDING'
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> mapOrder(rs))
                .optional();
    }

    public List<ItemRow> findItems(Collection<Long> orderIds) {
        if (orderIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                        SELECT order_id, order_item_id, item_type, item_name, quantity
                        FROM order_item
                        WHERE order_id IN (:orderIds)
                        ORDER BY order_id, order_item_id
                        """)
                .param("orderIds", orderIds)
                .query((rs, n) -> new ItemRow(
                        rs.getLong("order_id"),
                        rs.getLong("order_item_id"),
                        rs.getString("item_type"),
                        rs.getString("item_name"),
                        rs.getInt("quantity")))
                .list();
    }

    public List<ItemIngredientRow> findItemIngredients(long orderId) {
        return jdbc.sql("""
                        SELECT oii.order_item_id, oii.ingredient_name, oii.step_order
                        FROM order_item_ingredient oii
                        JOIN order_item oi ON oi.order_item_id = oii.order_item_id
                        WHERE oi.order_id = :orderId
                        ORDER BY oii.order_item_id, oii.step_order, oii.ingredient_id
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> new ItemIngredientRow(
                        rs.getLong("order_item_id"),
                        rs.getString("ingredient_name"),
                        rs.getInt("step_order")))
                .list();
    }

    /** 현재 상태가 from일 때만 바꾼다. 영향 행이 0이면 다른 직원이 먼저 바꾼 것이다 (DB설계 4.1) */
    public int changeStatus(long orderId, OrderStatus from, OrderStatus to) {
        return jdbc.sql("""
                        UPDATE orders
                        SET status = :to
                        WHERE order_id = :orderId AND status = :from
                        """)
                .param("to", to.name())
                .param("orderId", orderId)
                .param("from", from.name())
                .update();
    }

    private static OrderRow mapOrder(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new OrderRow(
                rs.getLong("order_id"),
                rs.getString("order_no"),
                rs.getString("order_type"),
                rs.getString("status"),
                rs.getInt("total_amount"),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("updated_at", LocalDateTime.class));
    }
}
