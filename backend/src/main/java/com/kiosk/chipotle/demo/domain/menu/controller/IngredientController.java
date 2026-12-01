package com.kiosk.chipotle.demo.domain.menu.controller;

import com.kiosk.chipotle.demo.domain.menu.dto.MenuDtos.IngredientGroupListResponse;
import com.kiosk.chipotle.demo.domain.menu.service.MenuService;
import com.kiosk.chipotle.demo.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ingredients")
@RequiredArgsConstructor
public class IngredientController {

    private final MenuService menuService;

    @GetMapping
    public ResponseEntity<ApiResponse<IngredientGroupListResponse>> getIngredients() {
        return ResponseEntity.ok(ApiResponse.ok("단계별 재료 목록 조회 성공", menuService.getIngredients()));
    }
}