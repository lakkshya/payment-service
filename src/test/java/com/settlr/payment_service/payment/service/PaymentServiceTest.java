package com.settlr.payment_service.payment.service;

import com.settlr.payment_service.idempotency.entity.IdempotencyKey;
import com.settlr.payment_service.idempotency.exception.IdempotencyConflictException;
import com.settlr.payment_service.idempotency.repository.IdempotencyRepository;
import com.settlr.payment_service.idempotency.service.RequestHashService;
import com.settlr.payment_service.merchant.entity.Merchant;
import com.settlr.payment_service.merchant.enums.MerchantStatus;
import com.settlr.payment_service.merchant.repository.MerchantRepository;
import com.settlr.payment_service.payment.dto.PaymentCreateRequest;
import com.settlr.payment_service.payment.dto.PaymentCreateResponse;
import com.settlr.payment_service.payment.entity.Payment;
import com.settlr.payment_service.payment.enums.CaptureMode;
import com.settlr.payment_service.payment.enums.PaymentMethod;
import com.settlr.payment_service.payment.enums.PaymentStatus;
import com.settlr.payment_service.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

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

        // Arrange

        UUID merchantId = UUID.randomUUID();

        Merchant merchant = mock(Merchant.class);

        when(merchant.getStatus()).thenReturn(MerchantStatus.ACTIVE);

        when(merchantRepository.findByIdForUpdate(merchantId))
                .thenReturn(Optional.of(merchant));

        when(requestHashService.generatePaymentHash(
                any(), any(), any(), any(), any()
        )).thenReturn("sample-hash");

        when(idempotencyRepository.findByMerchant_IdAndIdempotencyKey(
                merchantId, "idem-123"
        )).thenReturn(Optional.empty());

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentCreateRequest request = new PaymentCreateRequest(
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        // Act

        PaymentCreateResponse response = paymentService.createPayment(
                merchantId,
                "idem-123",
                request
        );

        // Assert

        assertNotNull(response);
        assertEquals("ORDER-001", response.merchantOrderId());
        assertEquals(PaymentStatus.CREATED, response.status());

        verify(paymentRepository).save(any(Payment.class));
        verify(idempotencyRepository).save(any(IdempotencyKey.class));
    }


    @Test
    void shouldReturnExistingPaymentWhenSameIdempotencyKeyAndRequestIsUsed() {

        // Arrange

        UUID merchantId = UUID.randomUUID();

        Merchant merchant = mock(Merchant.class);

        when(merchant.getStatus()).thenReturn(MerchantStatus.ACTIVE);

        when(merchantRepository.findByIdForUpdate(merchantId))
                .thenReturn(Optional.of(merchant));

        when(requestHashService.generatePaymentHash(
                any(), any(), any(), any(), any()
        )).thenReturn("sample-hash");

        Payment existingPayment = new Payment(
                merchant,
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        IdempotencyKey existingKey = new IdempotencyKey();
        existingKey.setRequestHash("sample-hash");
        existingKey.setPayment(existingPayment);

        when(idempotencyRepository.findByMerchant_IdAndIdempotencyKey(
                merchantId, "idem-123"
        )).thenReturn(Optional.of(existingKey));

        PaymentCreateRequest request = new PaymentCreateRequest(
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        // Act

        PaymentCreateResponse response = paymentService.createPayment(
                merchantId,
                "idem-123",
                request
        );

        // Assert

        assertNotNull(response);
        assertEquals("ORDER-001", response.merchantOrderId());
        assertEquals(PaymentStatus.CREATED, response.status());

        verify(paymentRepository, never()).save(any(Payment.class));
        verify(idempotencyRepository, never()).save(any(IdempotencyKey.class));
    }


    @Test
    void shouldThrowConflictWhenSameIdempotencyKeyIsUsedWithDifferentRequest() {

        // Arrange

        UUID merchantId = UUID.randomUUID();

        Merchant merchant = mock(Merchant.class);

        when(merchant.getStatus()).thenReturn(MerchantStatus.ACTIVE);

        when(merchantRepository.findByIdForUpdate(merchantId))
                .thenReturn(Optional.of(merchant));

        when(requestHashService.generatePaymentHash(
                any(), any(), any(), any(), any()
        )).thenReturn("different-hash");

        IdempotencyKey existingKey = new IdempotencyKey();
        existingKey.setRequestHash("original-hash");

        when(idempotencyRepository.findByMerchant_IdAndIdempotencyKey(
                merchantId, "idem-123"
        )).thenReturn(Optional.of(existingKey));

        PaymentCreateRequest request = new PaymentCreateRequest(
                "ORDER-001",
                100000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        // Act & Assert

        assertThrows(
                IdempotencyConflictException.class,
                () -> paymentService.createPayment(
                        merchantId,
                        "idem-123",
                        request
                )
        );

        verify(paymentRepository, never()).save(any(Payment.class));

        verify(idempotencyRepository, never())
                .save(any(IdempotencyKey.class));
    }


    @Test
    void shouldRejectPaymentCreationWhenMerchantIsInactive() {

        // Arrange

        UUID merchantId = UUID.randomUUID();

        Merchant merchant = mock(Merchant.class);

        when(merchant.getStatus()).thenReturn(MerchantStatus.INACTIVE);

        when(merchantRepository.findByIdForUpdate(merchantId))
                .thenReturn(Optional.of(merchant));

        PaymentCreateRequest request = new PaymentCreateRequest(
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        // Act & Assert

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(
                        merchantId,
                        "idem-123",
                        request
                )
        );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode()
        );

        verifyNoInteractions(requestHashService);
        verifyNoInteractions(idempotencyRepository);
        verifyNoInteractions(paymentRepository);
    }


    @Test
    void shouldThrowNotFoundWhenMerchantDoesNotExist() {

        // Arrange

        UUID merchantId = UUID.randomUUID();

        when(merchantRepository.findByIdForUpdate(merchantId))
                .thenReturn(Optional.empty());

        PaymentCreateRequest request = new PaymentCreateRequest(
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        // Act & Assert

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(
                        merchantId,
                        "idem-123",
                        request
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(requestHashService);
        verifyNoInteractions(idempotencyRepository);
        verifyNoInteractions(paymentRepository);
    }

    @Test
    void shouldUpdatePaymentStatusWhenTransitionIsValid() {
        UUID paymentId = UUID.randomUUID();

        Payment payment = new Payment(
                null,
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        when(paymentRepository.findById(paymentId))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Payment updatedPayment = paymentService.updatePaymentStatus(
                paymentId,
                PaymentStatus.PENDING
        );

        assertNotNull(updatedPayment);
        assertEquals(PaymentStatus.PENDING, updatedPayment.getStatus());

        verify(paymentRepository).findById(paymentId);
        verify(paymentRepository).saveAndFlush(payment);
    }

    @Test
    void shouldRejectPaymentStatusUpdateWhenTransitionIsInvalid() {
        UUID paymentId = UUID.randomUUID();

        Payment payment = new Payment(
                null,
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        when(paymentRepository.findById(paymentId))
                .thenReturn(Optional.of(payment));

        assertThrows(
                IllegalStateException.class,
                () -> paymentService.updatePaymentStatus(
                        paymentId,
                        PaymentStatus.CAPTURED
                )
        );

        assertEquals(PaymentStatus.CREATED, payment.getStatus());

        verify(paymentRepository).findById(paymentId);
        verify(paymentRepository, never()).saveAndFlush(any(Payment.class));
    }

    @Test
    void shouldThrowNotFoundWhenPaymentDoesNotExist() {
        UUID paymentId = UUID.randomUUID();

        when(paymentRepository.findById(paymentId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.updatePaymentStatus(
                        paymentId,
                        PaymentStatus.PENDING
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(paymentRepository).findById(paymentId);
        verify(paymentRepository, never()).saveAndFlush(any(Payment.class));
    }

    @Test
    void shouldThrowConflictWhenPaymentIsModifiedConcurrently() {
        UUID paymentId = UUID.randomUUID();

        Payment payment = new Payment(
                null,
                "ORDER-001",
                50000L,
                "INR",
                PaymentMethod.CARD,
                CaptureMode.AUTOMATIC
        );

        when(paymentRepository.findById(paymentId))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenThrow(
                        new ObjectOptimisticLockingFailureException(
                                Payment.class,
                                paymentId
                        )
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.updatePaymentStatus(
                        paymentId,
                        PaymentStatus.PENDING
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(paymentRepository).findById(paymentId);
        verify(paymentRepository).saveAndFlush(payment);
    }

}
