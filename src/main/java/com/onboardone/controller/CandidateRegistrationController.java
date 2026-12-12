package com.onboardone.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Base64;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;

@Controller
public class CandidateRegistrationController {

    private final CandidateAccountRepository candidateRepository;
    private final PasswordEncoder passwordEncoder;

    public CandidateRegistrationController(
            CandidateAccountRepository candidateRepository,
            PasswordEncoder passwordEncoder) {
        this.candidateRepository = candidateRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Screen 1: Confirm the candidate account/email.
    @GetMapping("/register")
    public String showCreateAccount(
            @RequestParam(name = "token", required = false) String token,
            Model model) {

        CandidateAccount candidate = findValidCandidate(token);

        if (candidate == null) {
            model.addAttribute("errorMessage",
                    "This registration link is invalid or has expired. Please contact the onboarding administrator.");
            return "register";
        }

        if (candidate.isRegistrationCompleted()) {
            model.addAttribute("errorMessage",
                    "Your registration has already been completed. Please sign in.");
            return "register";
        }

        model.addAttribute("token", token);
        model.addAttribute("candidateEmail", candidate.getUsername());
        return "register";
    }

    // Move from the email screen to the password screen.
    @PostMapping("/register/continue")
    public String continueToPassword(
            @RequestParam("token") String token,
            Model model) {

        CandidateAccount candidate = findValidCandidate(token);

        if (candidate == null) {
            model.addAttribute("errorMessage",
                    "This registration link is invalid or has expired. Please contact the onboarding administrator.");
            return "register";
        }

        if (candidate.isRegistrationCompleted()) {
            model.addAttribute("errorMessage",
                    "Your registration has already been completed. Please sign in.");
            return "register";
        }

        return "redirect:/register/password?token=" + token;
    }

    // Screen 2: Create password.
    @GetMapping("/register/password")
    public String showCreatePassword(
            @RequestParam(name = "token", required = false) String token,
            Model model) {

        CandidateAccount candidate = findValidCandidate(token);

        if (candidate == null) {
            model.addAttribute("errorMessage",
                    "This registration link is invalid or has expired. Please contact the onboarding administrator.");
            return "register";
        }

        if (candidate.isRegistrationCompleted()) {
            model.addAttribute("errorMessage",
                    "Your registration has already been completed. Please sign in.");
            return "register";
        }

        model.addAttribute("token", token);
        model.addAttribute("candidateEmail", candidate.getUsername());
        return "register-password";
    }

    @PostMapping("/register/password")
    public String completeRegistration(
            @RequestParam("token") String token,
            @RequestParam("password") String password,
            @RequestParam("confirmPassword") String confirmPassword,
            Model model,
            RedirectAttributes redirect) {

        CandidateAccount candidate = findValidCandidate(token);

        if (candidate == null) {
            model.addAttribute("errorMessage",
                    "This registration link is invalid or has expired. Please contact the onboarding administrator.");
            return "register";
        }

        if (candidate.isRegistrationCompleted()) {
            model.addAttribute("errorMessage",
                    "Your registration has already been completed. Please sign in.");
            return "register";
        }

        if (password == null || password.length() < 8) {
            populatePasswordModel(model, token, candidate,
                    "Password must contain at least 8 characters.");
            return "register-password";
        }

        if (!password.equals(confirmPassword)) {
            populatePasswordModel(model, token, candidate,
                    "Password and confirm password do not match.");
            return "register-password";
        }

        candidate.setPasswordHash(passwordEncoder.encode(password));
        candidate.setRegistrationCompleted(true);
        candidate.setMustChangePassword(false);
        candidate.setRegistrationTokenHash(null);
        candidate.setRegistrationTokenExpiry(null);
        candidateRepository.save(candidate);

        redirect.addFlashAttribute("successMessage",
                "Registration completed successfully. Please sign in to continue.");
        return "redirect:/login";
    }

    private CandidateAccount findValidCandidate(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        try {
            String tokenHash = sha256(token);
            CandidateAccount candidate = candidateRepository
                    .findByRegistrationTokenHash(tokenHash)
                    .orElse(null);

            if (candidate == null
                    || candidate.getRegistrationTokenExpiry() == null
                    || !candidate.getRegistrationTokenExpiry().isAfter(LocalDateTime.now())) {
                return null;
            }

            return candidate;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to validate registration token.", exception);
        }
    }

    private void populatePasswordModel(
            Model model, String token, CandidateAccount candidate, String errorMessage) {
        model.addAttribute("token", token);
        model.addAttribute("candidateEmail", candidate.getUsername());
        model.addAttribute("errorMessage", errorMessage);
    }

    private String sha256(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }
}
