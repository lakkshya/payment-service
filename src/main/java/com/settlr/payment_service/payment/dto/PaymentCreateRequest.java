package com.settlr.payment_service.payment.dto;

import com.settlr.payment_service.payment.enums.CaptureMode;
import com.settlr.payment_service.payment.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PaymentCreateRequest(
        @NotBlank(message = "Merchant order ID is required")
        @Size(max = 100)
        String merchantOrderId,

        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be greater than zero")
        Long amount,

        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3)
        String currency,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @NotNull(message = "Capture mode is required")
        CaptureMode captureMode
) {
}
