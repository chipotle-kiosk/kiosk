package com.kiosk.chipotle.demo.menu;

import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import com.kiosk.chipotle.demo.menu.MenuRepository.ComboIngredientRow;
import com.kiosk.chipotle.demo.menu.MenuRepository.ComboRow;
import com.kiosk.chipotle.demo.menu.MenuRepository.GroupRow;
import com.kiosk.chipotle.demo.menu.MenuRepository.IngredientRow;
import com.kiosk.chipotle.demo.menu.dto.ComboDetailResponse;
import com.kiosk.chipotle.demo.menu.dto.ComboListResponse;
import com.kiosk.chipotle.demo.menu.dto.IngredientGroupsResponse;
import com.kiosk.chipotle.demo.menu.dto.SideMenusResponse;
import com.kiosk.chipotle.demo.menu.enums.PriceType;
import com.kiosk.chipotle.demo.menu.enums.SideCategory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 메뉴 조회 (API명세 3.1~3.4).
 * 추천 조합 가격은 저장하지 않고 구성 재료 가격의 합으로 계산한다 (DB설계 5.1).
 * 구성 재료 중 품절이 하나라도 있으면 조합도 품절이다 (DB설계 3.3).
 */
@Service
public class MenuService {

    private static final int TOP_COMBO_COUNT = 6;
    private static final int PROTEIN_STEP = 4;

    private final MenuRepository repository;

    public MenuService(MenuRepository repository) {
        this.repository = repository;
    }

    /** #1 추천 조합 목록 (상위 6개, 순위순) */
    @Transactional(readOnly = true)
    public ComboListResponse getCombos() {
        List<ComboRow> combos = repository.findTopCombos(TOP_COMBO_COUNT);
        Map<Long, List<ComboIngredientRow>> ingredientsByCombo = repository
                .findComboIngredients(combos.stream().map(ComboRow::comboId).toList())
                .stream()
                .collect(Collectors.groupingBy(ComboIngredientRow::comboId));

        List<ComboListResponse.Combo> result = combos.stream()
                .map(combo -> {
                    List<ComboIngredientRow> rows = ingredientsByCombo.getOrDefault(combo.comboId(), List.of());
                    return new ComboListResponse.Combo(
                            combo.comboId(),
                            combo.name(),
                            combo.description(),
                            combo.imageUrl(),
                            combo.displayRank(),
                            totalPrice(rows),
                            allAvailable(rows),
                            rows.stream()
                                    .map(r -> new ComboListResponse.Ingredient(r.ingredientId(), r.name(), r.stepOrder()))
                                    .toList());
                })
                .toList();
        return new ComboListResponse(result);
    }

    /** #2 추천 조합 상세. 없으면 404 COMBO_NOT_FOUND */
    @Transactional(readOnly = true)
    public ComboDetailResponse getCombo(long comboId) {
        ComboRow combo = repository.findComboById(comboId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMBO_NOT_FOUND));
        List<ComboIngredientRow> rows = repository.findComboIngredients(List.of(comboId));

        return new ComboDetailResponse(
                combo.comboId(),
                combo.name(),
                combo.description(),
                combo.imageUrl(),
                combo.displayRank(),
                totalPrice(rows),
                allAvailable(rows),
                rows.stream().filter(r -> !r.available()).map(ComboIngredientRow::ingredientId).toList(),
                rows.stream()
                        .map(r -> new ComboDetailResponse.Ingredient(
                                r.ingredientId(), r.name(), r.groupId(), r.groupName(),
                                r.stepOrder(), r.price(), r.available()))
                        .toList());
    }

    /** #3 재료그룹과 재료 (stepOrder 순) */
    @Transactional(readOnly = true)
    public IngredientGroupsResponse getIngredientGroups() {
        Map<Long, List<IngredientRow>> ingredientsByGroup = repository.findAllIngredients().stream()
                .collect(Collectors.groupingBy(IngredientRow::groupId));

        List<IngredientGroupsResponse.Group> groups = repository.findAllGroups().stream()
                .map((GroupRow g) -> new IngredientGroupsResponse.Group(
                        g.groupId(),
                        g.name(),
                        g.stepOrder(),
                        g.minSelect(),
                        g.maxSelect(),
                        g.minSelect() >= 1,
                        g.stepOrder() == PROTEIN_STEP ? PriceType.BASE : PriceType.EXTRA,
                        ingredientsByGroup.getOrDefault(g.groupId(), List.of()).stream()
                                .map(i -> new IngredientGroupsResponse.Ingredient(
                                        i.ingredientId(), i.name(), i.price(), i.available()))
                                .toList()))
                .toList();
        return new IngredientGroupsResponse(groups);
    }

    /** #4 사이드·음료 목록. category가 null이면 전체 */
    @Transactional(readOnly = true)
    public SideMenusResponse getSideMenus(SideCategory category) {
        List<SideMenusResponse.SideMenu> sideMenus = repository.findSideMenus(category).stream()
                .map(s -> new SideMenusResponse.SideMenu(
                        s.sideMenuId(),
                        SideCategory.valueOf(s.category()),
                        s.name(),
                        s.description(),
                        s.price(),
                        s.imageUrl(),
                        s.available()))
                .toList();
        return new SideMenusResponse(sideMenus);
    }

    private static int totalPrice(List<ComboIngredientRow> rows) {
        return rows.stream().mapToInt(ComboIngredientRow::price).sum();
    }

    private static boolean allAvailable(List<ComboIngredientRow> rows) {
        return rows.stream().allMatch(ComboIngredientRow::available);
    }
}
