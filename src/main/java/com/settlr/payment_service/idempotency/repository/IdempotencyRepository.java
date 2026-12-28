package com.settlr.payment_service.idempotency.repository;

import com.settlr.payment_service.idempotency.entity.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface IdempotencyRepository extends JpaRepository<IdempotencyKey, UUID> {
    Optional<IdempotencyKey> findByMerchant_IdAndIdempotencyKey(
            UUID merchantId,
            String idempotencyKey
    );
}
