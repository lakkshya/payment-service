package com.settlr.payment_service.payment.enums;

public enum PaymentStatus {
    CREATED,
    PENDING,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    CANCELLED,
    UNKNOWN;

    public boolean canTransitionTo(PaymentStatus nextStatus) {
        return switch (this) {
            case CREATED ->
                nextStatus == PENDING || nextStatus == CANCELLED;

            case PENDING ->
                nextStatus == AUTHORIZED ||
                        nextStatus == FAILED ||
                        nextStatus == CANCELLED ||
                        nextStatus == UNKNOWN;

            case AUTHORIZED ->
                nextStatus == CAPTURED ||
                        nextStatus == CANCELLED;

            case UNKNOWN ->
                nextStatus == AUTHORIZED ||
                        nextStatus == FAILED;

            case CAPTURED, FAILED, CANCELLED -> false;
        };
    }
}
