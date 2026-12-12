
package com.onboardone.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;

@Service
public class EmailVerificationService {

    private final JavaMailSender mailSender;
    private final CandidateAccountRepository candidateRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    public EmailVerificationService(
            JavaMailSender mailSender,
            CandidateAccountRepository candidateRepository) {

        this.mailSender = mailSender;
        this.candidateRepository = candidateRepository;
    }

    public void sendVerificationOtp(CandidateAccount candidate) {

        String otp = String.format("%06d",
                secureRandom.nextInt(1_000_000));

        candidate.setEmailVerificationCodeHash(hashOtp(otp));
        candidate.setEmailVerificationCodeExpiry(
                LocalDateTime.now().plusMinutes(5));

        candidateRepository.save(candidate);

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(candidate.getUsername());
        message.setSubject("OnboardOne - Email Verification OTP");
        message.setText(
                "Hello " + candidate.getCandidateName() + ",\n\n"
                + "Your OnboardOne email verification OTP is: "
                + otp + "\n\n"
                + "This OTP is valid for 5 minutes.\n"
                + "Please do not share this code with anyone.\n\n"
                + "Regards,\nOnboardOne Team"
        );

        mailSender.send(message);
    }

    public boolean verifyOtp(
            CandidateAccount candidate,
            String enteredOtp) {

        if (enteredOtp == null
                || !enteredOtp.matches("\\d{6}")) {
            return false;
        }

        if (candidate.getEmailVerificationCodeHash() == null
                || candidate.getEmailVerificationCodeExpiry() == null) {
            return false;
        }

        if (LocalDateTime.now().isAfter(
                candidate.getEmailVerificationCodeExpiry())) {
            return false;
        }

        String enteredHash = hashOtp(enteredOtp);

        boolean valid = MessageDigest.isEqual(
                enteredHash.getBytes(StandardCharsets.UTF_8),
                candidate.getEmailVerificationCodeHash()
                        .getBytes(StandardCharsets.UTF_8));

        if (valid) {
            candidate.setEmailVerified(true);
            candidate.setRegistrationCompleted(true);
            candidate.setEmailVerificationCodeHash(null);
            candidate.setEmailVerificationCodeExpiry(null);

            candidateRepository.save(candidate);
        }

        return valid;
    }

    private String hashOtp(String otp) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    otp.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash verification OTP", exception);
        }
    }
}
