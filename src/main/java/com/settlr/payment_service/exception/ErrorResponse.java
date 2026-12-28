package com.settlr.payment_service.exception;

public record ErrorResponse(
        int staus,
        String error,
        String message
) {
}
