package com.settlr.payment_service.payment.service;

import com.settlr.payment_service.idempotency.repository.IdempotencyRepository;
import com.settlr.payment_service.idempotency.service.RequestHashService;
import com.settlr.payment_service.merchant.entity.Merchant;
import com.settlr.payment_service.merchant.enums.MerchantStatus;
import com.settlr.payment_service.merchant.repository.MerchantRepository;
import com.settlr.payment_service.payment.entity.Payment;
import com.settlr.payment_service.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private IdempotencyRepository idempotencyRepository;

    @Mock
    private RequestHashService requestHashService;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        // Mockito initializes mocks and injects dependencies.
    }

    @Test
    void shouldCreatePaymentWithCreatedStatus() {
        // We'll implement this test in the next step.
    }
}
