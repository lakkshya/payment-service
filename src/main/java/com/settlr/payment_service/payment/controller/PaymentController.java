package com.settlr.payment_service.payment.controller;

import com.settlr.payment_service.payment.dto.PaymentCreateRequest;
import com.settlr.payment_service.payment.dto.PaymentCreateResponse;
import com.settlr.payment_service.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentCreateResponse> createPayment(
            @RequestHeader("Merchant-Id")UUID merchantId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PaymentCreateRequest request
    ) {
        PaymentCreateResponse response = paymentService.createPayment(
                merchantId,
                idempotencyKey,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
