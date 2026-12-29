package com.settlr.payment_service.payment.controller;

import com.settlr.payment_service.exception.GlobalExceptionHandler;
import com.settlr.payment_service.payment.entity.Payment;
import com.settlr.payment_service.payment.enums.PaymentMethod;
import com.settlr.payment_service.payment.enums.CaptureMode;
import com.settlr.payment_service.payment.enums.PaymentStatus;
import com.settlr.payment_service.payment.service.PaymentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        PaymentController paymentController =
                new PaymentController(paymentService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(paymentController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldUpdatePaymentStatusSuccessfully() throws Exception {

        UUID paymentId = UUID.randomUUID();

        Payment payment = new Payment(
                null,
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        payment.updateStatus(PaymentStatus.PENDING);

        when(paymentService.updatePaymentStatus(
                paymentId,
                PaymentStatus.PENDING
        )).thenReturn(payment);

        mockMvc.perform(
                        patch("/api/v1/payments/{paymentId}/status", paymentId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "status": "PENDING"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchantOrderId").value("ORDER-001"))
                .andExpect(jsonPath("$.amount").value(50000))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(paymentService).updatePaymentStatus(
                paymentId,
                PaymentStatus.PENDING
        );
    }

    @Test
    void shouldReturnBadRequestWhenPaymentStatusIsMissing() throws Exception {

        UUID paymentId = UUID.randomUUID();

        mockMvc.perform(
                        patch("/api/v1/payments/{paymentId}/status", paymentId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {}
                            """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void shouldReturnBadRequestWhenPaymentStatusIsInvalid() throws Exception {

        UUID paymentId = UUID.randomUUID();

        mockMvc.perform(
                        patch("/api/v1/payments/{paymentId}/status", paymentId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "status": "PROCESSING"
                            }
                            """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }

    @Test
    void shouldReturnBadRequestWhenPaymentStatusTransitionIsInvalid() throws Exception {

        UUID paymentId = UUID.randomUUID();

        when(paymentService.updatePaymentStatus(
                paymentId,
                PaymentStatus.CAPTURED
        )).thenThrow(
                new IllegalStateException(
                        "Invalid payment status transition: CREATED -> CAPTURED"
                )
        );

        mockMvc.perform(
                        patch("/api/v1/payments/{paymentId}/status", paymentId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "status": "CAPTURED"
                            }
                            """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error")
                        .value("Invalid Payment Status Transition"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid payment status transition: CREATED -> CAPTURED"));

        verify(paymentService).updatePaymentStatus(
                paymentId,
                PaymentStatus.CAPTURED
        );
    }

    @Test
    void shouldReturnNotFoundWhenPaymentDoesNotExist() throws Exception {

        UUID paymentId = UUID.randomUUID();

        when(paymentService.updatePaymentStatus(
                paymentId,
                PaymentStatus.PENDING
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                )
        );

        mockMvc.perform(
                        patch("/api/v1/payments/{paymentId}/status", paymentId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                        {
                            "status": "PENDING"
                        }
                        """)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Payment not found"));

        verify(paymentService).updatePaymentStatus(
                paymentId,
                PaymentStatus.PENDING
        );
    }

    @Test
    void shouldReturnConflictWhenPaymentIsModifiedConcurrently() throws Exception {

        UUID paymentId = UUID.randomUUID();

        when(paymentService.updatePaymentStatus(
                paymentId,
                PaymentStatus.PENDING
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment was modified by another request. Please retry."
                )
        );

        mockMvc.perform(
                        patch("/api/v1/payments/{paymentId}/status", paymentId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "status": "PENDING"
                            }
                            """)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Payment was modified by another request. Please retry."));

        verify(paymentService).updatePaymentStatus(
                paymentId,
                PaymentStatus.PENDING
        );
    }
}