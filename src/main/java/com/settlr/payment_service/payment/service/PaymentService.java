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
import com.settlr.payment_service.payment.enums.PaymentStatus;
import com.settlr.payment_service.payment.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final MerchantRepository merchantRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final RequestHashService requestHashService;

    public PaymentService(PaymentRepository paymentRepository, MerchantRepository merchantRepository, IdempotencyRepository idempotencyRepository, RequestHashService requestHashService) {
        this.paymentRepository = paymentRepository;
        this.merchantRepository = merchantRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.requestHashService = requestHashService;
    }

    @Transactional
    public PaymentCreateResponse createPayment(UUID merchantId, String idempotencyKey, PaymentCreateRequest request) {
        Merchant merchant = merchantRepository.findByIdForUpdate(merchantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Merchant not found"
                ));

        if(merchant.getStatus() != MerchantStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Merchant is inactive"
            );
        }

        String requestHash = requestHashService.generatePaymentHash(
                request.merchantOrderId(),
                request.amount(),
                request.currency(),
                request.paymentMethod().name(),
                request.captureMode().name()
        );

        Optional<IdempotencyKey> existingKey = idempotencyRepository
                .findByMerchant_IdAndIdempotencyKey(
                        merchantId,
                        idempotencyKey
                );

        if(existingKey.isPresent()) {
            IdempotencyKey storedKey = existingKey.get();
            //same key, different payload
            if(!storedKey.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException(
                        "Idempotency key already used with a different request"
                );
            }

            //same key, same payload
            return mapToResponse(storedKey.getPayment());
        }

        Payment payment = new Payment(
                merchant,
                request.merchantOrderId(),
                request.amount(),
                request.currency(),
                request.paymentMethod(),
                request.captureMode()
        );

        Payment savedPayment = paymentRepository.save(payment);

        IdempotencyKey newKey = new IdempotencyKey();

        newKey.setMerchant(merchant);
        newKey.setIdempotencyKey(idempotencyKey);
        newKey.setRequestHash(requestHash);
        newKey.setPayment(savedPayment);

        idempotencyRepository.save(newKey);

        return mapToResponse(savedPayment);
    }

    @Transactional
    public Payment updatePaymentStatus(UUID paymentId, PaymentStatus newStatus) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        payment.updateStatus(newStatus);

        try {
            return paymentRepository.saveAndFlush(payment);
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment was modified by another request. Please retry.",
                    ex
            );
        }
    }

    private PaymentCreateResponse mapToResponse(Payment payment) {
        return new PaymentCreateResponse(
                payment.getId(),
                payment.getMerchantOrderId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod(),
                payment.getCaptureMode(),
                payment.getStatus(),
                payment.getCreatedAt()
        );
    }
}
