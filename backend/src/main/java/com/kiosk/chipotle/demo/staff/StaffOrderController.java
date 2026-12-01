package com.kiosk.chipotle.demo.staff;

import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import com.kiosk.chipotle.demo.order.enums.OrderStatus;
import com.kiosk.chipotle.demo.staff.dto.StaffOrderDetailResponse;
import com.kiosk.chipotle.demo.staff.dto.StaffOrderListResponse;
import com.kiosk.chipotle.demo.staff.dto.StatusChangeRequest;
import com.kiosk.chipotle.demo.staff.dto.StatusChangeResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * 직원용 주문 API. X-Staff-Key 검사는 StaffAuthInterceptor가 먼저 한다 (WebConfig).
 */
@RestController
@RequestMapping("/api/staff/orders")
public class StaffOrderController {

    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private final StaffOrderService staffOrderService;

    public StaffOrderController(StaffOrderService staffOrderService) {
        this.staffOrderService = staffOrderService;
    }

    /** #10 주문 목록. status는 PAID·COOKING·READY·PICKED_UP 중 하나(PENDING은 400), date는 YYYY-MM-DD */
    @GetMapping
    public StaffOrderListResponse list(@RequestParam(name = "status", required = false) OrderStatus status,
                                       @RequestParam(name = "date", required = false) String date) {
        if (status == OrderStatus.PENDING) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return staffOrderService.getOrders(status, parseDate(date));
    }

    /** #11 주문 상세 */
    @GetMapping("/{orderId}")
    public StaffOrderDetailResponse get(@PathVariable("orderId") long orderId) {
        return staffOrderService.getOrder(orderId);
    }

    /** #12 상태 변경 */
    @PatchMapping("/{orderId}/status")
    public StatusChangeResponse changeStatus(@PathVariable("orderId") long orderId,
                                             @Valid @RequestBody StatusChangeRequest request) {
        return staffOrderService.changeStatus(orderId, request.from(), request.to());
    }

    // 없으면 null(날짜 제한 없음). 형식이 틀리거나 없는 날짜(2026-02-30)면 400
    private static LocalDate parseDate(String date) {
        if (date == null) {
            return null;
        }
        if (!DATE.matcher(date).matches()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }
}
