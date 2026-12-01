package com.kiosk.chipotle.demo.menu;

import com.kiosk.chipotle.demo.menu.enums.SideCategory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 메뉴 조회 (API명세 3.1~3.4). 모든 SQL은 파라미터 바인딩(Prepared Statement)을 쓴다.
 */
@Repository
public class MenuRepository {

    private final JdbcClient jdbc;

    public MenuRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record ComboRow(long comboId, String name, String description, String imageUrl, int displayRank) {
    }

    public record ComboIngredientRow(long comboId, long ingredientId, String name, long groupId, String groupName,
                                     int stepOrder, int price, boolean available) {
    }

    public record GroupRow(long groupId, String name, int stepOrder, int minSelect, int maxSelect) {
    }

    public record IngredientRow(long ingredientId, long groupId, String name, int price, boolean available) {
    }

    public record SideMenuRow(long sideMenuId, String category, String name, String description, int price,
                              String imageUrl, boolean available) {
    }

    /** 추천 순위 상위 limit개. 순위가 같으면 combo_id 순 */
    public List<ComboRow> findTopCombos(int limit) {
        return jdbc.sql("""
                        SELECT combo_id, name, description, image_url, display_rank
                        FROM recommended_combo
                        ORDER BY display_rank, combo_id
                        LIMIT :limit
                        """)
                .param("limit", limit)
                .query((rs, n) -> new ComboRow(
                        rs.getLong("combo_id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getString("image_url"),
                        rs.getInt("display_rank")))
                .list();
    }

    public Optional<ComboRow> findComboById(long comboId) {
        return jdbc.sql("""
                        SELECT combo_id, name, description, image_url, display_rank
                        FROM recommended_combo
                        WHERE combo_id = :comboId
                        """)
                .param("comboId", comboId)
                .query((rs, n) -> new ComboRow(
                        rs.getLong("combo_id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getString("image_url"),
                        rs.getInt("display_rank")))
                .optional();
    }

    /** 조합별 구성 재료. 단계 순서, 재료 ID 순 */
    public List<ComboIngredientRow> findComboIngredients(Collection<Long> comboIds) {
        if (comboIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                        SELECT ci.combo_id, i.ingredient_id, i.name, g.group_id, g.name AS group_name,
                               g.step_order, i.extra_price, i.available
                        FROM recommended_combo_ingredient ci
                        JOIN ingredient i       ON i.ingredient_id = ci.ingredient_id
                        JOIN ingredient_group g ON g.group_id = i.group_id
                        WHERE ci.combo_id IN (:comboIds)
                        ORDER BY ci.combo_id, g.step_order, i.ingredient_id
                        """)
                .param("comboIds", comboIds)
                .query((rs, n) -> new ComboIngredientRow(
                        rs.getLong("combo_id"),
                        rs.getLong("ingredient_id"),
                        rs.getString("name"),
                        rs.getLong("group_id"),
                        rs.getString("group_name"),
                        rs.getInt("step_order"),
                        rs.getInt("extra_price"),
                        rs.getBoolean("available")))
                .list();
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

    public List<IngredientRow> findAllIngredients() {
        return jdbc.sql("""
                        SELECT ingredient_id, group_id, name, extra_price, available
                        FROM ingredient
                        ORDER BY group_id, ingredient_id
                        """)
                .query((rs, n) -> new IngredientRow(
                        rs.getLong("ingredient_id"),
                        rs.getLong("group_id"),
                        rs.getString("name"),
                        rs.getInt("extra_price"),
                        rs.getBoolean("available")))
                .list();
    }

    /** category가 null이면 전체 */
    public List<SideMenuRow> findSideMenus(SideCategory category) {
        return jdbc.sql("""
                        SELECT side_menu_id, category, name, description, price, image_url, available
                        FROM side_menu
                        WHERE (:category IS NULL OR category = :category)
                        ORDER BY side_menu_id
                        """)
                .param("category", category == null ? null : category.name())
                .query((rs, n) -> new SideMenuRow(
                        rs.getLong("side_menu_id"),
                        rs.getString("category"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getInt("price"),
                        rs.getString("image_url"),
                        rs.getBoolean("available")))
                .list();
    }
}
