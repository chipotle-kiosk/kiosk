package com.kiosk.chipotle.demo.payment;

import com.kiosk.chipotle.demo.payment.dto.PaymentRequest;
import com.kiosk.chipotle.demo.payment.dto.PaymentResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** #8 결제 요청. 승인 201, 거절 402, 결과 불명확 503 (API명세 3.8) */
    @PostMapping("/api/orders/{orderId}/payments")
    public ResponseEntity<PaymentResponse.Approved> pay(@PathVariable("orderId") long orderId,
                                                        @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(201).body(paymentService.pay(orderId, request.method()));
    }
}
