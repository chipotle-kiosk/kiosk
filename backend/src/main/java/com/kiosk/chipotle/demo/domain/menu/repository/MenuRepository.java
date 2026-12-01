package com.kiosk.chipotle.demo.domain.menu.repository;

import com.kiosk.chipotle.demo.domain.menu.entity.Menu;
import com.kiosk.chipotle.demo.domain.menu.entity.MenuCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MenuRepository extends JpaRepository<Menu, Long> {
    List<Menu> findAllByOrderByMenuIdAsc();
    List<Menu> findByCategoryOrderByMenuIdAsc(MenuCategory category);
}
