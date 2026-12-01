package com.kiosk.chipotle.demo.domain.staff.service;

import com.kiosk.chipotle.demo.domain.order.entity.Order;
import com.kiosk.chipotle.demo.domain.order.entity.OrderItem;
import com.kiosk.chipotle.demo.domain.order.entity.OrderStatus;
import com.kiosk.chipotle.demo.domain.order.repository.OrderRepository;
import com.kiosk.chipotle.demo.domain.staff.dto.StaffOrderDtos.*;
import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffOrderService {

    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final List<OrderStatus> ACTIVE_STAFF_STATUSES = List.of(
            OrderStatus.PAID,
            OrderStatus.PREPARING,
            OrderStatus.READY,
            OrderStatus.COMPLETED
    );

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public StaffOrderListResponse getStaffOrders(String statusParam) {
        List<Order> orders;
        if (statusParam == null || statusParam.isBlank()) {
            orders = orderRepository.findByStatusInOrderByCreatedAtAsc(ACTIVE_STAFF_STATUSES);
        } else {
            OrderStatus targetStatus = parseAllowedStatus(statusParam);
            orders = orderRepository.findByStatusOrderByCreatedAtAsc(targetStatus);
        }

        List<StaffOrderDto> orderDtos = orders.stream()
                .map(this::toStaffOrderDto)
                .toList();

        return StaffOrderListResponse.builder()
                .orders(orderDtos)
                .build();
    }

    @Transactional
    public UpdateOrderStatusResponse updateOrderStatus(String orderNo, UpdateOrderStatusRequest request) {
        Order order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        OrderStatus nextStatus;
        try {
            nextStatus = OrderStatus.valueOf(request.getNextStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "유효하지 않은 주문 상태 값입니다.");
        }

        OrderStatus previousStatus = order.getStatus();
        if (!previousStatus.canTransitionTo(nextStatus)) {
            throw new BusinessException(
                    ErrorCode.INVALID_ORDER_STATUS_TRANSITION,
                    String.format("현재 상태(%s)에서 %s(으)로 변경할 수 없습니다.", previousStatus, nextStatus)
            );
        }

        order.changeStatus(nextStatus);

        return UpdateOrderStatusResponse.builder()
                .orderNo(order.getOrderNo())
                .previousStatus(previousStatus.name())
                .currentStatus(nextStatus.name())
                .updatedAt(order.getUpdatedAt().format(ISO_FORMAT))
                .build();
    }

    private OrderStatus parseAllowedStatus(String statusParam) {
        try {
            OrderStatus status = OrderStatus.valueOf(statusParam.toUpperCase());
            if (!ACTIVE_STAFF_STATUSES.contains(status)) {
                throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "조회할 수 없는 주문 상태 필터입니다: " + statusParam);
            }
            return status;
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "유효하지 않은 주문 상태입니다: " + statusParam);
        }
    }

    private StaffOrderDto toStaffOrderDto(Order order) {
        return StaffOrderDto.builder()
                .orderNo(order.getOrderNo())
                .orderType(order.getOrderType().name())
                .status(order.getStatus().name())
                .totalAmount(order.getTotalAmount())
                .createdAt(order.getCreatedAt().format(ISO_FORMAT))
                .items(order.getItems().stream().map(this::toStaffOrderItemDto).toList())
                .build();
    }

    private StaffOrderItemDto toStaffOrderItemDto(OrderItem item) {
        return StaffOrderItemDto.builder()
                .itemName(item.getItemName())
                .quantity(item.getQuantity())
                .ingredients(parseIngredientsJson(item.getSelectedIngredientsJson()))
                .build();
    }

    private List<String> parseIngredientsJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        String trimmed = json.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        }
        if (trimmed.isEmpty()) {
            return List.of();
        }
        return java.util.Arrays.stream(trimmed.split(","))
                .map(s -> s.trim().replaceAll("^\"|\"$", ""))
                .filter(s -> !s.isEmpty())
                .toList();
    }
}