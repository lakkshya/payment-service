package com.settlr.payment_service.payment.dto;

import com.settlr.payment_service.payment.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;

public record PaymentStatusUpdateRequest(
        @NotNull(message = "Payment status is required")
        PaymentStatus status
) {}
