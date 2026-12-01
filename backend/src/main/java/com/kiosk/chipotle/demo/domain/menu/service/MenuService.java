package com.kiosk.chipotle.demo.domain.menu.service;

import com.kiosk.chipotle.demo.domain.menu.dto.MenuDtos.*;
import com.kiosk.chipotle.demo.domain.menu.entity.*;
import com.kiosk.chipotle.demo.domain.menu.repository.*;
import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MenuService {

    private final MenuRepository menuRepository;
    private final IngredientGroupRepository ingredientGroupRepository;
    private final IngredientRepository ingredientRepository;

    public MenuListResponse getMenus(String category) {
        List<Menu> menus;
        if (category == null || category.isBlank()) {
            menus = menuRepository.findAllByOrderByMenuIdAsc();
        } else {
            try {
                MenuCategory menuCategory = MenuCategory.valueOf(category.toUpperCase());
                menus = menuRepository.findByCategoryOrderByMenuIdAsc(menuCategory);
            } catch (IllegalArgumentException e) {
                throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "유효하지 않은 카테고리입니다: " + category);
            }
        }
        return MenuListResponse.builder()
                .items(menus.stream().map(MenuItemDto::from).toList())
                .build();
    }

    public IngredientGroupListResponse getIngredients() {
        List<IngredientGroup> groups = ingredientGroupRepository.findAllByOrderByStepOrderAsc();
        return IngredientGroupListResponse.builder()
                .groups(groups.stream().map(IngredientGroupDto::from).toList())
                .build();
    }

    public ValidateMenuResponse validateCustomMenu(ValidateMenuRequest request) {
        Integer quantity = request.getQuantity();
        if (quantity == null || quantity < 1 || quantity > 10) {
            throw new BusinessException(ErrorCode.INVALID_QUANTITY);
        }

        List<Long> ids = request.getIngredientIds();
        Set<Long> uniqueIds = new HashSet<>(ids);
        if (uniqueIds.size() != ids.size()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "중복된 재료 ID가 포함되어 있습니다.");
        }

        List<Ingredient> selectedIngredients = ingredientRepository.findByIngredientIdIn(ids);
        if (selectedIngredients.size() != uniqueIds.size()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "존재하지 않는 재료 ID가 포함되어 있습니다.");
        }

        for (Ingredient ing : selectedIngredients) {
            if (!Boolean.TRUE.equals(ing.getAvailable())) {
                Map<String, Object> detail = Map.of(
                        "ingredientId", ing.getIngredientId(),
                        "name", ing.getName()
                );
                throw new BusinessException(
                        ErrorCode.SOLD_OUT_INGREDIENT,
                        "품절된 재료가 포함되어 있습니다: " + ing.getName(),
                        detail
                );
            }
        }

        List<IngredientGroup> allGroups = ingredientGroupRepository.findAllByOrderByStepOrderAsc();
        Map<Long, List<Ingredient>> groupedSelection = selectedIngredients.stream()
                .collect(Collectors.groupingBy(i -> i.getGroup().getGroupId()));

        for (IngredientGroup group : allGroups) {
            int selectedCount = groupedSelection.getOrDefault(group.getGroupId(), List.of()).size();
            if (selectedCount < group.getMinSelect() || selectedCount > group.getMaxSelect()) {
                Map<String, Object> errorData = new LinkedHashMap<>();
                errorData.put("stepOrder", group.getStepOrder());
                errorData.put("groupName", group.getName());
                errorData.put("minSelect", group.getMinSelect());
                errorData.put("maxSelect", group.getMaxSelect());
                errorData.put("selectedCount", selectedCount);

                String msg = selectedCount < group.getMinSelect()
                        ? String.format("필수 단계(%s)는 최소 %d개 이상 선택해야 합니다.", group.getName(), group.getMinSelect())
                        : String.format("단계(%s)는 최대 %d개까지 선택할 수 있습니다.", group.getName(), group.getMaxSelect());

                throw new BusinessException(ErrorCode.INVALID_INGREDIENT_SELECTION, msg, errorData);
            }
        }

        int unitPrice = selectedIngredients.stream()
                .mapToInt(Ingredient::getPrice)
                .sum();
        int subtotal = unitPrice * quantity;

        String summaryText = buildSummaryText(allGroups, groupedSelection);

        return ValidateMenuResponse.builder()
                .valid(true)
                .unitPrice(unitPrice)
                .quantity(quantity)
                .subtotal(subtotal)
                .summaryText(summaryText)
                .build();
    }

    private String buildSummaryText(List<IngredientGroup> allGroups, Map<Long, List<Ingredient>> groupedSelection) {
        NumberFormat nf = NumberFormat.getInstance(Locale.KOREA);
        List<String> stepSummaries = new ArrayList<>();

        for (IngredientGroup group : allGroups) {
            List<Ingredient> list = groupedSelection.getOrDefault(group.getGroupId(), List.of());
            if (list.isEmpty()) continue;

            list.sort(Comparator.comparing(Ingredient::getIngredientId));
            String joined = list.stream()
                    .map(ing -> {
                        if (group.getStepOrder() != 4 && ing.getPrice() > 0) {
                            return String.format("%s(+%s원)", ing.getName(), nf.format(ing.getPrice()));
                        }
                        return ing.getName();
                    })
                    .collect(Collectors.joining(", "));
            stepSummaries.add(joined);
        }
        return String.join(" / ", stepSummaries);
    }
}