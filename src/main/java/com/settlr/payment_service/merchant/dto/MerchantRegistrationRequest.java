package com.settlr.payment_service.merchant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MerchantRegistrationRequest(
        @NotBlank(message = "Merchant name is required")
        @Size(max = 150, message = "Merchant name cannot exceed 150 characters")
        String name
) {
}