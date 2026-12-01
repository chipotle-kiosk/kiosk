package com.kiosk.chipotle.demo.order;

import com.kiosk.chipotle.demo.order.enums.ItemType;
import com.kiosk.chipotle.demo.order.enums.OrderType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 주문 저장·조회. 모든 SQL은 파라미터 바인딩(Prepared Statement)을 쓴다.
 */
@Repository
public class OrderRepository {

    private final JdbcClient jdbc;

    public OrderRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record MemberRow(long memberId, String memberNo, String nickname) {
    }

    public record SideMenuRow(long sideMenuId, String name, int price, boolean available) {
    }

    public record OrderRow(long orderId, String orderNo, String orderType, String status, int totalAmount,
                           Long memberId, LocalDateTime createdAt, LocalDateTime updatedAt) {
    }

    public record ItemRow(long orderItemId, String itemType, Long sideMenuId, String itemName,
                          int quantity, int unitPrice, int subtotal) {
    }

    public record ItemIngredientRow(long orderItemId, long ingredientId, String ingredientName,
                                    int stepOrder, int price) {
    }

    public record PaymentRow(long paymentId, String method, int amount, String result, LocalDateTime attemptedAt) {
    }

    // ---------- 조회: 주문 생성 검증용 ----------

    public Optional<MemberRow> findMemberByNo(String memberNo) {
        return jdbc.sql("SELECT member_id, member_no, nickname FROM member WHERE member_no = :memberNo")
                .param("memberNo", memberNo)
                .query((rs, n) -> new MemberRow(
                        rs.getLong("member_id"), rs.getString("member_no"), rs.getString("nickname")))
                .optional();
    }

    public Optional<MemberRow> findMemberById(long memberId) {
        return jdbc.sql("SELECT member_id, member_no, nickname FROM member WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query((rs, n) -> new MemberRow(
                        rs.getLong("member_id"), rs.getString("member_no"), rs.getString("nickname")))
                .optional();
    }

    public Optional<SideMenuRow> findSideMenu(long sideMenuId) {
        return jdbc.sql("SELECT side_menu_id, name, price, available FROM side_menu WHERE side_menu_id = :id")
                .param("id", sideMenuId)
                .query((rs, n) -> new SideMenuRow(
                        rs.getLong("side_menu_id"), rs.getString("name"),
                        rs.getInt("price"), rs.getBoolean("available")))
                .optional();
    }

    // ---------- 저장 ----------

    public long insertOrder(LocalDate orderDate, OrderType orderType, int totalAmount, Long memberId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO orders (order_date, order_no, order_type, status, total_amount, member_id)
                        VALUES (:orderDate, NULL, :orderType, 'PENDING', :totalAmount, :memberId)
                        """)
                .param("orderDate", orderDate)
                .param("orderType", orderType.name())
                .param("totalAmount", totalAmount)
                .param("memberId", memberId, Types.BIGINT)
                .update(keyHolder);
        return requireKey(keyHolder);
    }

    public long insertOrderItem(long orderId, ItemType itemType, Long sideMenuId, String itemName,
                                int quantity, int unitPrice, int subtotal) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO order_item
                            (order_id, item_type, side_menu_id, item_name, quantity, unit_price, subtotal)
                        VALUES
                            (:orderId, :itemType, :sideMenuId, :itemName, :quantity, :unitPrice, :subtotal)
                        """)
                .param("orderId", orderId)
                .param("itemType", itemType.name())
                .param("sideMenuId", sideMenuId, Types.BIGINT)
                .param("itemName", itemName)
                .param("quantity", quantity)
                .param("unitPrice", unitPrice)
                .param("subtotal", subtotal)
                .update(keyHolder);
        return requireKey(keyHolder);
    }

    public void insertOrderItemIngredient(long orderItemId, long ingredientId, String ingredientName,
                                          int stepOrder, int price) {
        jdbc.sql("""
                        INSERT INTO order_item_ingredient
                            (order_item_id, ingredient_id, ingredient_name, step_order, price)
                        VALUES
                            (:orderItemId, :ingredientId, :ingredientName, :stepOrder, :price)
                        """)
                .param("orderItemId", orderItemId)
                .param("ingredientId", ingredientId)
                .param("ingredientName", ingredientName)
                .param("stepOrder", stepOrder)
                .param("price", price)
                .update();
    }

    // ---------- 조회: 주문 ----------

    public Optional<OrderRow> findOrder(long orderId) {
        return jdbc.sql("""
                        SELECT order_id, order_no, order_type, status, total_amount,
                               member_id, created_at, updated_at
                        FROM orders
                        WHERE order_id = :orderId
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> new OrderRow(
                        rs.getLong("order_id"),
                        rs.getString("order_no"),
                        rs.getString("order_type"),
                        rs.getString("status"),
                        rs.getInt("total_amount"),
                        rs.getObject("member_id", Long.class),
                        rs.getObject("created_at", LocalDateTime.class),
                        rs.getObject("updated_at", LocalDateTime.class)))
                .optional();
    }

    public List<ItemRow> findItems(long orderId) {
        return jdbc.sql("""
                        SELECT order_item_id, item_type, side_menu_id, item_name,
                               quantity, unit_price, subtotal
                        FROM order_item
                        WHERE order_id = :orderId
                        ORDER BY order_item_id
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> new ItemRow(
                        rs.getLong("order_item_id"),
                        rs.getString("item_type"),
                        rs.getObject("side_menu_id", Long.class),
                        rs.getString("item_name"),
                        rs.getInt("quantity"),
                        rs.getInt("unit_price"),
                        rs.getInt("subtotal")))
                .list();
    }

    public List<ItemIngredientRow> findItemIngredients(long orderId) {
        return jdbc.sql("""
                        SELECT oii.order_item_id, oii.ingredient_id, oii.ingredient_name,
                               oii.step_order, oii.price
                        FROM order_item_ingredient oii
                        JOIN order_item oi ON oi.order_item_id = oii.order_item_id
                        WHERE oi.order_id = :orderId
                        ORDER BY oii.order_item_id, oii.step_order, oii.ingredient_id
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> new ItemIngredientRow(
                        rs.getLong("order_item_id"),
                        rs.getLong("ingredient_id"),
                        rs.getString("ingredient_name"),
                        rs.getInt("step_order"),
                        rs.getInt("price")))
                .list();
    }

    /** 가장 늦은 결제 시도 (attempted_at이 같으면 payment_id가 큰 쪽) */
    public Optional<PaymentRow> findLastPayment(long orderId) {
        return jdbc.sql("""
                        SELECT payment_id, method, amount, result, attempted_at
                        FROM payment
                        WHERE order_id = :orderId
                        ORDER BY attempted_at DESC, payment_id DESC
                        LIMIT 1
                        """)
                .param("orderId", orderId)
                .query((rs, n) -> new PaymentRow(
                        rs.getLong("payment_id"),
                        rs.getString("method"),
                        rs.getInt("amount"),
                        rs.getString("result"),
                        rs.getObject("attempted_at", LocalDateTime.class)))
                .optional();
    }

    private static long requireKey(KeyHolder keyHolder) {
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("생성된 키를 받지 못했습니다.");
        }
        return key.longValue();
    }
}