package com.kiosk.chipotle.demo.domain.menu.dto;

import com.kiosk.chipotle.demo.domain.menu.entity.Ingredient;
import com.kiosk.chipotle.demo.domain.menu.entity.IngredientGroup;
import com.kiosk.chipotle.demo.domain.menu.entity.Menu;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

public class MenuDtos {

    @Getter
    @Builder
    public static class MenuListResponse {
        private List<MenuItemDto> items;
    }

    @Getter
    @Builder
    public static class MenuItemDto {
        private Long menuId;
        private String category;
        private String name;
        private String description;
        private Integer basePrice;
        private String imageUrl;
        private Boolean available;

        public static MenuItemDto from(Menu m) {
            return MenuItemDto.builder()
                    .menuId(m.getMenuId())
                    .category(m.getCategory().name())
                    .name(m.getName())
                    .description(m.getDescription())
                    .basePrice(m.getBasePrice())
                    .imageUrl(m.getImageUrl())
                    .available(m.getAvailable())
                    .build();
        }
    }

    @Getter
    @Builder
    public static class IngredientGroupListResponse {
        private List<IngredientGroupDto> groups;
    }

    @Getter
    @Builder
    public static class IngredientGroupDto {
        private Long groupId;
        private Integer stepOrder;
        private String name;
        private Integer minSelect;
        private Integer maxSelect;
        private List<IngredientDto> ingredients;

        public static IngredientGroupDto from(IngredientGroup g) {
            return IngredientGroupDto.builder()
                    .groupId(g.getGroupId())
                    .stepOrder(g.getStepOrder())
                    .name(g.getName())
                    .minSelect(g.getMinSelect())
                    .maxSelect(g.getMaxSelect())
                    .ingredients(g.getIngredients().stream().map(IngredientDto::from).toList())
                    .build();
        }
    }

    @Getter
    @Builder
    public static class IngredientDto {
        private Long ingredientId;
        private String name;
        private Integer price;
        private Boolean available;
        private String imageUrl;

        public static IngredientDto from(Ingredient i) {
            return IngredientDto.builder()
                    .ingredientId(i.getIngredientId())
                    .name(i.getName())
                    .price(i.getPrice())
                    .available(i.getAvailable())
                    .imageUrl(i.getImageUrl())
                    .build();
        }
    }

    @Getter
    public static class ValidateMenuRequest {
        @NotEmpty(message = "재료 ID 목록은 비어 있을 수 없습니다.")
        private List<Long> ingredientIds;

        @NotNull(message = "수량은 필수입니다.")
        private Integer quantity;
    }

    @Getter
    @Builder
    public static class ValidateMenuResponse {
        private Boolean valid;
        private Integer unitPrice;
        private Integer quantity;
        private Integer subtotal;
        private String summaryText;
    }
}
