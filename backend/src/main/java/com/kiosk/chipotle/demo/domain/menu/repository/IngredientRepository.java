package com.kiosk.chipotle.demo.domain.menu.repository;

import com.kiosk.chipotle.demo.domain.menu.entity.Ingredient;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {
    @EntityGraph(attributePaths = {"group"})
    List<Ingredient> findByIngredientIdIn(List<Long> ingredientIds);
}