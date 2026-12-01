package com.kiosk.chipotle.demo.order;

import com.kiosk.chipotle.demo.order.dto.CreateOrderRequest;
import com.kiosk.chipotle.demo.order.dto.CreateOrderResponse;
import com.kiosk.chipotle.demo.order.dto.OrderDetailResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** #7 주문 생성. 201 + Location: /api/orders/{orderId} */
    @PostMapping
    public ResponseEntity<CreateOrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        CreateOrderResponse response = orderService.create(request);
        return ResponseEntity.created(URI.create("/api/orders/" + response.orderId())).body(response);
    }

    /** #9 주문 상태와 마지막 결제 결과 조회 */
    @GetMapping("/{orderId}")
    public OrderDetailResponse get(@PathVariable("orderId") long orderId) {
        return orderService.get(orderId);
    }
}