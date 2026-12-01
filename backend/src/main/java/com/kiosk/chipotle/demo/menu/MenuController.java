package com.kiosk.chipotle.demo.menu;

import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import com.kiosk.chipotle.demo.menu.custom.CustomMenuResult;
import com.kiosk.chipotle.demo.menu.custom.CustomMenuService;
import com.kiosk.chipotle.demo.menu.dto.ComboDetailResponse;
import com.kiosk.chipotle.demo.menu.dto.ComboListResponse;
import com.kiosk.chipotle.demo.menu.dto.IngredientGroupsResponse;
import com.kiosk.chipotle.demo.menu.dto.SideMenusResponse;
import com.kiosk.chipotle.demo.menu.enums.SideCategory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/menu")
public class MenuController {

    // 쉼표로 구분한 숫자 ID 한 개 (앞뒤 공백 허용)
    private static final Pattern ID = Pattern.compile("\\d{1,18}");

    private final MenuService menuService;
    private final CustomMenuService customMenuService;

    public MenuController(MenuService menuService, CustomMenuService customMenuService) {
        this.menuService = menuService;
        this.customMenuService = customMenuService;
    }

    /** #1 추천 조합 목록 */
    @GetMapping("/combos")
    public ComboListResponse combos() {
        return menuService.getCombos();
    }

    /** #2 추천 조합 상세. 숫자가 아니면 400 (GlobalExceptionHandler) */
    @GetMapping("/combos/{comboId}")
    public ComboDetailResponse combo(@PathVariable("comboId") long comboId) {
        return menuService.getCombo(comboId);
    }

    /** #3 재료그룹과 재료 */
    @GetMapping("/ingredient-groups")
    public IngredientGroupsResponse ingredientGroups() {
        return menuService.getIngredientGroups();
    }

    /** #4 사이드·음료 목록. category는 SIDE, DRINK 또는 생략. 그 외 값은 400 */
    @GetMapping("/side-menus")
    public SideMenusResponse sideMenus(@RequestParam(name = "category", required = false) SideCategory category) {
        return menuService.getSideMenus(category);
    }

    /** #5 재료 선택 검증. 위반이 있어도 200에 valid: false (API명세 3.5) */
    @GetMapping("/custom/validate")
    public CustomMenuResult validate(@RequestParam(name = "ingredientIds", required = false) String ingredientIds) {
        return customMenuService.evaluate(parseIds(ingredientIds));
    }

    // "1,6,7" → [1, 6, 7]. 없거나 비어 있거나 숫자 목록이 아니면 400 INVALID_REQUEST
    private static List<Long> parseIds(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        List<Long> ids = new ArrayList<>();
        for (String part : raw.split(",", -1)) {
            String token = part.strip();
            if (!ID.matcher(token).matches()) {
                throw new BusinessException(ErrorCode.INVALID_REQUEST);
            }
            ids.add(Long.parseLong(token));
        }
        return ids;
    }
}
