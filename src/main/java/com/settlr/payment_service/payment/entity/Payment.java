package com.settlr.payment_service.payment.entity;

import com.settlr.payment_service.merchant.entity.Merchant;
import com.settlr.payment_service.payment.enums.CaptureMode;
import com.settlr.payment_service.payment.enums.PaymentMethod;
import com.settlr.payment_service.payment.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "merchant_id", nullable = false)
    private Merchant merchant;

    @Column(name = "merchant_order_id", nullable = false, length = 100)
    private String merchantOrderId;

    @Column(nullable = false)
    Long amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "capture_mode", nullable = false, length = 20)
    private CaptureMode captureMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Payment(
            Merchant merchant,
            String merchantOrderId,
            Long amount,
            String currency,
            PaymentMethod paymentMethod,
            CaptureMode captureMode
    ) {
        this.merchant = merchant;
        this.merchantOrderId = merchantOrderId;
        this.amount = amount;
        this.currency = currency;
        this.paymentMethod = paymentMethod;
        this.captureMode = captureMode;
        this.status = PaymentStatus.CREATED;
    }

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;

        if(this.status == null) {
            this.status = PaymentStatus.CREATED;
        }
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateStatus(PaymentStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Payment status cannot be null"
            );
        }

        if (!this.status.canTransitionTo(newStatus)) {
            throw new IllegalStateException(
                    "Invalid payment status transition: "
                            + this.status + " -> " + newStatus
            );
        }

        this.status = newStatus;
    }
}
