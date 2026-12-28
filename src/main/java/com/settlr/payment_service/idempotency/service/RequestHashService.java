package com.settlr.payment_service.idempotency.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class RequestHashService {
    public String generateHash(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "Failed to generate request hash", e
            );
        }
    }

    public String generatePaymentHash(
            String merchantOrderId,
            Long amount,
            String currency,
            String paymentMethod,
            String captureMode
    ) {
        String payload = String.join("|",
                encode(merchantOrderId),
                encode(String.valueOf(amount)),
                encode(currency),
                encode(paymentMethod),
                encode(captureMode)
        );

        return generateHash(payload);
    }

    private String encode(String value) {
        if (value == null) {
            return "-1:";
        }

        return value.length() + ":" + value;
    }
}
