package com.kiosk.chipotle.demo.domain.menu.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ingredient_group")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IngredientGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "group_id")
    private Long groupId;

    @Column(nullable = false)
    private String name;

    @Column(name = "step_order", nullable = false)
    private Integer stepOrder;

    @Column(name = "min_select", nullable = false)
    private Integer minSelect;

    @Column(name = "max_select", nullable = false)
    private Integer maxSelect;

    @OneToMany(mappedBy = "group", fetch = FetchType.LAZY)
    @OrderBy("ingredientId ASC")
    private List<Ingredient> ingredients = new ArrayList<>();
}
