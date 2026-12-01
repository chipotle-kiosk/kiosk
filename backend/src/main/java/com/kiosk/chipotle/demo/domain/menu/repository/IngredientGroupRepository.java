package com.kiosk.chipotle.demo.domain.menu.repository;

import com.kiosk.chipotle.demo.domain.menu.entity.IngredientGroup;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IngredientGroupRepository extends JpaRepository<IngredientGroup, Long> {
    @EntityGraph(attributePaths = {"ingredients"})
    List<IngredientGroup> findAllByOrderByStepOrderAsc();
}
