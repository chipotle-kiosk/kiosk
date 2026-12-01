package com.kiosk.chipotle.demo.staff;

import com.kiosk.chipotle.demo.global.common.KstTime;
import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import com.kiosk.chipotle.demo.order.enums.OrderStatus;
import com.kiosk.chipotle.demo.staff.StaffOrderRepository.ItemIngredientRow;
import com.kiosk.chipotle.demo.staff.StaffOrderRepository.ItemRow;
import com.kiosk.chipotle.demo.staff.StaffOrderRepository.OrderRow;
import com.kiosk.chipotle.demo.staff.dto.StaffOrderDetailResponse;
import com.kiosk.chipotle.demo.staff.dto.StaffOrderListResponse;
import com.kiosk.chipotle.demo.staff.dto.StatusChangeResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 직원용 주문 목록·상세·상태 변경 (API명세 3.10~3.12).
 * 상태 변경은 PAID → COOKING → READY → PICKED_UP 한 단계씩만 허용한다 (API명세 6.2).
 */
@Service
public class StaffOrderService {

    private static final Map<OrderStatus, OrderStatus> NEXT = Map.of(
            OrderStatus.PAID, OrderStatus.COOKING,
            OrderStatus.COOKING, OrderStatus.READY,
            OrderStatus.READY, OrderStatus.PICKED_UP);

    private final StaffOrderRepository repository;

    public StaffOrderService(StaffOrderRepository repository) {
        this.repository = repository;
    }

    /** #10 주문 목록. status에 PENDING은 컨트롤러에서 400으로 막는다 */
    @Transactional(readOnly = true)
    public StaffOrderListResponse getOrders(OrderStatus status, LocalDate date) {
        List<OrderRow> orders = repository.findOrders(status, date);
        Map<Long, List<ItemRow>> itemsByOrder = repository
                .findItems(orders.stream().map(OrderRow::orderId).toList())
                .stream()
                .collect(Collectors.groupingBy(ItemRow::orderId));

        return new StaffOrderListResponse(orders.stream()
                .map(o -> new StaffOrderListResponse.Order(
                        o.orderId(),
                        o.orderNo(),
                        o.orderType(),
                        o.status(),
                        o.totalAmount(),
                        itemsByOrder.getOrDefault(o.orderId(), List.of()).stream()
                                .map(i -> new StaffOrderListResponse.Item(i.itemName(), i.quantity()))
                                .toList(),
                        KstTime.format(o.updatedAt())))
                .toList());
    }

    /** #11 주문 상세. 없는 주문과 PENDING 주문은 404 */
    @Transactional(readOnly = true)
    public StaffOrderDetailResponse getOrder(long orderId) {
        OrderRow order = repository.findVisibleOrder(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        Map<Long, List<ItemIngredientRow>> ingredientsByItem = repository.findItemIngredients(orderId).stream()
                .collect(Collectors.groupingBy(ItemIngredientRow::orderItemId));

        List<StaffOrderDetailResponse.Item> items = repository.findItems(List.of(orderId)).stream()
                .map(i -> new StaffOrderDetailResponse.Item(
                        i.orderItemId(),
                        i.itemType(),
                        i.itemName(),
                        i.quantity(),
                        ingredientsByItem.getOrDefault(i.orderItemId(), List.of()).stream()
                                .map(g -> new StaffOrderDetailResponse.Ingredient(g.name(), g.stepOrder()))
                                .toList()))
                .toList();

        return new StaffOrderDetailResponse(order.orderId(), order.orderNo(), order.orderType(), order.status(),
                order.totalAmount(), items, KstTime.format(order.createdAt()), KstTime.format(order.updatedAt()));
    }

    /**
     * #12 상태 변경. 검사 순서 (API명세 3.12): 주문 존재(404) → 허용된 전이인지(422) → 조건부 UPDATE(0행이면 409).
     * 인증(401)과 요청 형식(400)은 이 메서드 전에 처리된다.
     */
    @Transactional
    public StatusChangeResponse changeStatus(long orderId, OrderStatus from, OrderStatus to) {
        repository.findVisibleOrder(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        if (NEXT.get(from) != to) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);
        }

        if (repository.changeStatus(orderId, from, to) == 0) {
            OrderRow current = repository.findVisibleOrder(orderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
            throw new BusinessException(ErrorCode.STATUS_CONFLICT,
                    new StatusChangeResponse.Conflict(orderId, current.status()));
        }

        OrderRow updated = repository.findVisibleOrder(orderId)
                .orElseThrow(() -> new IllegalStateException("변경한 주문을 다시 읽지 못함 orderId=" + orderId));
        return new StatusChangeResponse(updated.orderId(), updated.orderNo(), updated.status(),
                KstTime.format(updated.updatedAt()));
    }
}
