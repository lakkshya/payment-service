package com.settlr.payment_service.merchant.service;

import com.settlr.payment_service.merchant.dto.MerchantRegistrationRequest;
import com.settlr.payment_service.merchant.dto.MerchantRegistrationResponse;
import com.settlr.payment_service.merchant.entity.Merchant;
import com.settlr.payment_service.merchant.enums.MerchantStatus;
import com.settlr.payment_service.merchant.repository.MerchantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class MerchantService {
    private final MerchantRepository merchantRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public MerchantService(MerchantRepository merchantRepository) {
        this.merchantRepository = merchantRepository;
    }

    @Transactional
    public MerchantRegistrationResponse registerMerchant(MerchantRegistrationRequest request) {
        String apiKey = generateApiKey();
        String apiKeyHash = hashApiKey(apiKey);

        Merchant merchant = new Merchant();

        merchant.setName(request.name().trim());
        merchant.setApiKeyHash(apiKeyHash);
        merchant.setStatus(MerchantStatus.ACTIVE);

        Merchant savedMerchant = merchantRepository.save(merchant);

        return new MerchantRegistrationResponse(savedMerchant.getId(), savedMerchant.getName(), apiKey, savedMerchant.getStatus());
    }

    private String generateApiKey() {
        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        String encodedKey = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        return "pf_test_"+encodedKey;
    }

    private String hashApiKey(String apiKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(apiKey.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", e);
        }
    }
}
