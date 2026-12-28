package com.settlr.payment_service.payment.entity;

import com.settlr.payment_service.payment.enums.PaymentStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    private Payment createPayment() {
        return new Payment(
                null,
                "ORDER-001",
                50000L,
                "INR",
                null,
                null
        );
    }

    @Test
    void shouldAllowValidStatusTransition() {

        Payment payment = createPayment();

        payment.updateStatus(PaymentStatus.PENDING);

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
    }

    @Test
    void shouldRejectInvalidStatusTransition() {

        Payment payment = createPayment();

        assertThrows(
                IllegalStateException.class,
                () -> payment.updateStatus(PaymentStatus.CAPTURED)
        );

        assertEquals(PaymentStatus.CREATED, payment.getStatus());
    }

    @Test
    void shouldRejectNullStatus() {

        Payment payment = createPayment();

        assertThrows(
                IllegalArgumentException.class,
                () -> payment.updateStatus(null)
        );

        assertEquals(PaymentStatus.CREATED, payment.getStatus());
    }

    @Test
    void shouldNotAllowTransitionFromCaptured() {

        Payment payment = createPayment();

        payment.updateStatus(PaymentStatus.PENDING);
        payment.updateStatus(PaymentStatus.AUTHORIZED);
        payment.updateStatus(PaymentStatus.CAPTURED);

        assertThrows(
                IllegalStateException.class,
                () -> payment.updateStatus(PaymentStatus.FAILED)
        );

        assertEquals(PaymentStatus.CAPTURED, payment.getStatus());
    }

    @Test
    void shouldAllowTransitionFromUnknownToAuthorized() {

        Payment payment = createPayment();

        payment.updateStatus(PaymentStatus.PENDING);
        payment.updateStatus(PaymentStatus.UNKNOWN);
        payment.updateStatus(PaymentStatus.AUTHORIZED);

        assertEquals(PaymentStatus.AUTHORIZED, payment.getStatus());
    }
}
