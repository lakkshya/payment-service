package com.settlr.payment_service.merchant.dto;

import com.settlr.payment_service.merchant.enums.MerchantStatus;

import java.util.UUID;

public record MerchantRegistrationResponse(
        UUID merchantId,
        String name,
        String apiKey,
        MerchantStatus status
) {
}
