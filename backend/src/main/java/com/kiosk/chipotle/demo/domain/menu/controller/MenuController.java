package com.kiosk.chipotle.demo.domain.menu.controller;

import com.kiosk.chipotle.demo.domain.menu.dto.MenuDtos.*;
import com.kiosk.chipotle.demo.domain.menu.service.MenuService;
import com.kiosk.chipotle.demo.global.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/menus")
@RequiredArgsConstructor
public class MenuController {

    private final MenuService menuService;

    @GetMapping
    public ResponseEntity<ApiResponse<MenuListResponse>> getMenus(
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(ApiResponse.ok("메뉴 목록 조회 성공", menuService.getMenus(category)));
    }

    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<ValidateMenuResponse>> validateMenu(
            @Valid @RequestBody ValidateMenuRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("커스텀 메뉴 검증 및 가격 계산 완료", menuService.validateCustomMenu(request)));
    }
}
