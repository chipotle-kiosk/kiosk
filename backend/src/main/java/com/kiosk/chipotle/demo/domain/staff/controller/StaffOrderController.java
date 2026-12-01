package com.kiosk.chipotle.demo.domain.staff.controller;

import com.kiosk.chipotle.demo.domain.staff.dto.StaffOrderDtos.*;
import com.kiosk.chipotle.demo.domain.staff.service.StaffOrderService;
import com.kiosk.chipotle.demo.global.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/staff/orders")
@RequiredArgsConstructor
public class StaffOrderController {

    private static final Map<String, String> STATUS_LABELS = Map.of(
            "PREPARING", "조리중(PREPARING)",
            "READY", "준비완료(READY)",
            "COMPLETED", "수령완료(COMPLETED)"
    );

    private final StaffOrderService staffOrderService;

    @GetMapping
    public ResponseEntity<ApiResponse<StaffOrderListResponse>> getStaffOrders(
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(ApiResponse.ok("직원용 주문 현황 조회 성공", staffOrderService.getStaffOrders(status)));
    }

    @PatchMapping("/{orderNo}/status")
    public ResponseEntity<ApiResponse<UpdateOrderStatusResponse>> updateOrderStatus(
            @PathVariable String orderNo,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        UpdateOrderStatusResponse res = staffOrderService.updateOrderStatus(orderNo, request);
        String label = STATUS_LABELS.getOrDefault(res.getCurrentStatus(), res.getCurrentStatus());
        String msg = String.format("주문 상태가 '%s'으로 변경되었습니다.", label);
        return ResponseEntity.ok(ApiResponse.ok(msg, res));
    }
}
