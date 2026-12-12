package com.onboardone.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;

@Service
public class CandidateInvitationService {

    private final CandidateAccountRepository candidateRepository;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public CandidateInvitationService(CandidateAccountRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    /**
     * Creates a one-time registration token, stores only its hash,
     * persists the candidate, and returns the link for the admin to share.
     * The raw token is never stored in the database.
     */
    public String createRegistrationLink(CandidateAccount candidate) {
        try {
            byte[] randomBytes = new byte[32];
            new SecureRandom().nextBytes(randomBytes);

            String token = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(randomBytes);

            candidate.setRegistrationTokenHash(sha256(token));
            candidate.setRegistrationTokenExpiry(LocalDateTime.now().plusHours(24));
            candidate.setRegistrationCompleted(false);
            candidate.setEmailVerified(false);
            candidate.setMfaEnabled(false);

            candidateRepository.save(candidate);

            String normalizedBaseUrl = baseUrl.endsWith("/")
                    ? baseUrl.substring(0, baseUrl.length() - 1)
                    : baseUrl;

            return normalizedBaseUrl + "/register?token=" + token;

        } catch (Exception ex) {
            throw new IllegalStateException("Unable to generate candidate registration link.", ex);
        }
    }

    private String sha256(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }
}
