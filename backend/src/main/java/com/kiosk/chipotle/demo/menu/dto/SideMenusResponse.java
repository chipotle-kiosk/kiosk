package com.kiosk.chipotle.demo.menu.dto;

import com.kiosk.chipotle.demo.menu.enums.SideCategory;

import java.util.List;

/**
 * GET /api/menu/side-menus 응답 (API명세 3.4).
 */
public record SideMenusResponse(List<SideMenu> sideMenus) {

    public record SideMenu(
            long sideMenuId,
            SideCategory category,
            String name,
            String description,
            int price,
            String imageUrl,
            boolean available
    ) {
    }
}
