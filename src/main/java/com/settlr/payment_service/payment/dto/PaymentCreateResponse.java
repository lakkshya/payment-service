package com.settlr.payment_service.payment.dto;

import com.settlr.payment_service.payment.enums.CaptureMode;
import com.settlr.payment_service.payment.enums.PaymentMethod;
import com.settlr.payment_service.payment.enums.PaymentStatus;

import java.time.Instant;
import java.util.UUID;

public record PaymentCreateResponse(
        UUID paymentId,
        String merchantOrderId,
        Long amount,
        String currency,
        PaymentMethod paymentMethod,
        CaptureMode captureMode,
        PaymentStatus status,
        Instant createdAt
) {
}
