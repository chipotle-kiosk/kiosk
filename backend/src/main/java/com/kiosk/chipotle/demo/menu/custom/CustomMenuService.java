package com.kiosk.chipotle.demo.menu.custom;

import com.kiosk.chipotle.demo.global.error.Violation;
import com.kiosk.chipotle.demo.menu.custom.CustomMenuRepository.ComboIngredientRow;
import com.kiosk.chipotle.demo.menu.custom.CustomMenuRepository.GroupRow;
import com.kiosk.chipotle.demo.menu.custom.CustomMenuRepository.IngredientRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 재료 조합 검증, 가격 계산, 메뉴명 생성 (DB설계 5.1·5.2, API명세 3.5).
 * 재료 검증 API(3.5)와 주문 생성(3.7)이 같은 규칙을 쓰도록 이 서비스 하나로 처리한다.
 */
@Service
public class CustomMenuService {

    private static final int FORM_STEP = 1;
    private static final String CUSTOM_NAME_PREFIX = "직접 만든 ";

    private final CustomMenuRepository repository;

    public CustomMenuService(CustomMenuRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public CustomMenuResult evaluate(List<Long> ingredientIds) {
        List<Violation> violations = new ArrayList<>();

        // 1. 중복 검사
        Set<Long> selected = new LinkedHashSet<>();
        Set<Long> duplicated = new LinkedHashSet<>();
        for (Long id : ingredientIds) {
            if (!selected.add(id)) {
                duplicated.add(id);
            }
        }
        duplicated.forEach(id -> violations.add(Violation.ingredientDuplicated(id)));

        // 2. 존재·품절 검사
        Map<Long, IngredientRow> found = repository.findIngredientsByIds(selected).stream()
                .collect(Collectors.toMap(IngredientRow::ingredientId, Function.identity()));
        for (Long id : selected) {
            IngredientRow row = found.get(id);
            if (row == null) {
                violations.add(Violation.ingredientNotFound(id));
            } else if (!row.available()) {
                violations.add(Violation.ingredientUnavailable(id, row.name()));
            }
        }

        // 3. 그룹별 개수 검사 (재료가 없는 그룹도 0개로 검사해 필수 그룹 누락을 잡는다)
        Map<Long, Integer> countByGroup = new HashMap<>();
        found.values().forEach(row -> countByGroup.merge(row.groupId(), 1, Integer::sum));
        for (GroupRow group : repository.findAllGroups()) {
            int count = countByGroup.getOrDefault(group.groupId(), 0);
            if (count < group.minSelect() || count > group.maxSelect()) {
                violations.add(Violation.ingredientCount(
                        group.groupId(), group.name(), group.minSelect(), group.maxSelect(), count));
            }
        }

        // 4. 가격 계산 (위반이 있어도 계산한다)
        List<CustomMenuResult.Item> items = found.values().stream()
                .sorted(Comparator.comparingInt(IngredientRow::stepOrder)
                        .thenComparingLong(IngredientRow::ingredientId))
                .map(row -> new CustomMenuResult.Item(
                        row.ingredientId(), row.name(), row.groupId(), row.stepOrder(), row.price()))
                .toList();
        int price = items.stream().mapToInt(CustomMenuResult.Item::price).sum();

        if (!violations.isEmpty()) {
            return new CustomMenuResult(false, price, null, null, items, violations);
        }

        // 5. 메뉴명 (위반이 없을 때만)
        MatchedCombo combo = findMatchingCombo(selected);
        if (combo != null) {
            return new CustomMenuResult(true, price, combo.name(), combo.comboId(), items, List.of());
        }
        return new CustomMenuResult(true, price, customName(items), null, items, List.of());
    }

    private record MatchedCombo(long comboId, String name) {
    }

    // 선택한 재료 집합과 구성이 정확히 같은 추천 조합. 여럿이면 display_rank가 낮은 쪽 (쿼리 정렬 순서)
    private MatchedCombo findMatchingCombo(Set<Long> selected) {
        Map<Long, Set<Long>> comboSets = new LinkedHashMap<>();
        Map<Long, String> names = new HashMap<>();
        for (ComboIngredientRow row : repository.findAllComboIngredients()) {
            comboSets.computeIfAbsent(row.comboId(), k -> new LinkedHashSet<>()).add(row.ingredientId());
            names.put(row.comboId(), row.comboName());
        }
        for (Map.Entry<Long, Set<Long>> entry : comboSets.entrySet()) {
            if (entry.getValue().equals(selected)) {
                return new MatchedCombo(entry.getKey(), names.get(entry.getKey()));
            }
        }
        return null;
    }

    // "직접 만든 {형태 재료명}". 형태 재료가 여럿이면 "·"로 잇는다.
    private static String customName(List<CustomMenuResult.Item> items) {
        String forms = items.stream()
                .filter(item -> item.stepOrder() == FORM_STEP)
                .map(CustomMenuResult.Item::name)
                .collect(Collectors.joining("·"));
        return CUSTOM_NAME_PREFIX + forms;
    }
}