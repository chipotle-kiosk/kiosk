package com.kiosk.chipotle.demo.menu.custom;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 재료 검증·가격·메뉴명 계산에 필요한 조회. 모든 SQL은 파라미터 바인딩(Prepared Statement)을 쓴다.
 */
@Repository
public class CustomMenuRepository {

    private final JdbcClient jdbc;

    public CustomMenuRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record GroupRow(long groupId, String name, int stepOrder, int minSelect, int maxSelect) {
    }

    public record IngredientRow(long ingredientId, String name, int price, boolean available,
                                long groupId, int stepOrder) {
    }

    public record ComboIngredientRow(long comboId, String comboName, int displayRank, long ingredientId) {
    }

    public List<GroupRow> findAllGroups() {
        return jdbc.sql("""
                        SELECT group_id, name, step_order, min_select, max_select
                        FROM ingredient_group
                        ORDER BY step_order
                        """)
                .query((rs, n) -> new GroupRow(
                        rs.getLong("group_id"),
                        rs.getString("name"),
                        rs.getInt("step_order"),
                        rs.getInt("min_select"),
                        rs.getInt("max_select")))
                .list();
    }

    public List<IngredientRow> findIngredientsByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                        SELECT i.ingredient_id, i.name, i.extra_price, i.available, g.group_id, g.step_order
                        FROM ingredient i
                        JOIN ingredient_group g ON g.group_id = i.group_id
                        WHERE i.ingredient_id IN (:ids)
                        """)
                .param("ids", ids)
                .query((rs, n) -> new IngredientRow(
                        rs.getLong("ingredient_id"),
                        rs.getString("name"),
                        rs.getInt("extra_price"),
                        rs.getBoolean("available"),
                        rs.getLong("group_id"),
                        rs.getInt("step_order")))
                .list();
    }

    /** 추천 조합 구성 재료. 순위가 높은(display_rank가 작은) 조합부터 나온다. */
    public List<ComboIngredientRow> findAllComboIngredients() {
        return jdbc.sql("""
                        SELECT c.combo_id, c.name, c.display_rank, ci.ingredient_id
                        FROM recommended_combo c
                        JOIN recommended_combo_ingredient ci ON ci.combo_id = c.combo_id
                        ORDER BY c.display_rank, c.combo_id
                        """)
                .query((rs, n) -> new ComboIngredientRow(
                        rs.getLong("combo_id"),
                        rs.getString("name"),
                        rs.getInt("display_rank"),
                        rs.getLong("ingredient_id")))
                .list();
    }
}