
package com.onboardone.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;
import com.onboardone.service.EmailVerificationService;

@Controller
public class EmailVerificationController {

    private final CandidateAccountRepository candidateRepository;
    private final EmailVerificationService emailVerificationService;
    
    private static final Logger logger =
            LoggerFactory.getLogger(EmailVerificationController.class);

    public EmailVerificationController(
            CandidateAccountRepository candidateRepository,
            EmailVerificationService emailVerificationService) {

        this.candidateRepository = candidateRepository;
        this.emailVerificationService = emailVerificationService;
    }

    @GetMapping("/email-verification")
    public String showVerificationPage(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        CandidateAccount candidate = getCandidate(userDetails);

        if (candidate == null) {
            return "redirect:/login";
        }

        if (candidate.isMustChangePassword()) {
            return "redirect:/change-password";
        }

        if (candidate.isEmailVerified()) {
            return "redirect:/terms";
        }

        model.addAttribute("candidateEmail", candidate.getUsername());

        return "email-verification";
    }

    @PostMapping("/email-verification/send")
    public String sendOtp(
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirect) {

        CandidateAccount candidate = getCandidate(userDetails);

        if (candidate == null) {
            return "redirect:/login";
        }

        if (candidate.isMustChangePassword()) {
            return "redirect:/change-password";
        }

        if (candidate.isEmailVerified()) {
            return "redirect:/terms";
        }

        try {
            emailVerificationService.sendVerificationOtp(candidate);

            redirect.addFlashAttribute(
                    "successMessage",
                    "Verification OTP sent to your registered email.");

        } catch (Exception exception) {

            logger.error("Failed to send candidate verification OTP",
                    exception);

            redirect.addFlashAttribute(
                    "errorMessage",
                    "Unable to send OTP. Please check the application console.");
        }

        return "redirect:/email-verification";
    }

    @PostMapping("/email-verification/verify")
    public String verifyOtp(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("otp") String otp,
            RedirectAttributes redirect) {

        CandidateAccount candidate = getCandidate(userDetails);

        if (candidate == null) {
            return "redirect:/login";
        }

        if (candidate.isMustChangePassword()) {
            return "redirect:/change-password";
        }

        if (candidate.isEmailVerified()) {
            return "redirect:/terms";
        }

        boolean verified =
                emailVerificationService.verifyOtp(candidate, otp);

        if (!verified) {
            redirect.addFlashAttribute(
                    "errorMessage",
                    "Invalid or expired OTP. Please request a new OTP.");

            return "redirect:/email-verification";
        }

        redirect.addFlashAttribute(
                "successMessage",
                "Email verified successfully.");

        return "redirect:/terms";
    }

    private CandidateAccount getCandidate(UserDetails userDetails) {

        if (userDetails == null) {
            return null;
        }

        return candidateRepository
                .findByUsernameIgnoreCase(userDetails.getUsername())
                .orElse(null);
    }
}
