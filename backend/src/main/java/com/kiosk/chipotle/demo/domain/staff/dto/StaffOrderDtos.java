package com.kiosk.chipotle.demo.domain.staff.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

public class StaffOrderDtos {

    @Getter
    @Builder
    public static class StaffOrderListResponse {
        private List<StaffOrderDto> orders;
    }

    @Getter
    @Builder
    public static class StaffOrderDto {
        private String orderNo;
        private String orderType;
        private String status;
        private Integer totalAmount;
        private String createdAt;
        private List<StaffOrderItemDto> items;
    }

    @Getter
    @Builder
    public static class StaffOrderItemDto {
        private String itemName;
        private Integer quantity;
        private List<String> ingredients;
    }

    @Getter
    public static class UpdateOrderStatusRequest {
        @NotBlank(message = "변경할 목표 상태(nextStatus)는 필수입니다.")
        private String nextStatus;
    }

    @Getter
    @Builder
    public static class UpdateOrderStatusResponse {
        private String orderNo;
        private String previousStatus;
        private String currentStatus;
        private String updatedAt;
    }
}