
package com.onboardone.controller;

import org.springframework.security.core.Authentication;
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
public class ChangePasswordController {

    private final CandidateAccountRepository candidateRepository;
    private final PasswordEncoder passwordEncoder;

    public ChangePasswordController(
            CandidateAccountRepository candidateRepository,
            PasswordEncoder passwordEncoder) {
        this.candidateRepository = candidateRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/change-password")
    public String showChangePasswordPage(
            Authentication authentication,
            Model model) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(authentication.getName())
                .orElse(null);

        if (candidate == null) {
            return "redirect:/login";
        }

        if (!candidate.isMustChangePassword()) {
            return "redirect:/dashboard";
        }

        model.addAttribute("candidateName", candidate.getCandidateName());

        return "change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            Authentication authentication,
            Model model,
            RedirectAttributes redirect) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(authentication.getName())
                .orElse(null);

        if (candidate == null) {
            return "redirect:/login";
        }

        if (!candidate.isMustChangePassword()) {
            return "redirect:/dashboard";
        }

        if (newPassword == null || newPassword.length() < 12
                || newPassword.length() > 30) {

            model.addAttribute("errorMessage",
                    "Password must contain between 12 and 30 characters.");
            model.addAttribute("candidateName", candidate.getCandidateName());

            return "change-password";
        }

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("errorMessage",
                    "New password and confirmation password do not match.");
            model.addAttribute("candidateName", candidate.getCandidateName());

            return "change-password";
        }

        if (passwordEncoder.matches(
                newPassword, candidate.getPasswordHash())) {

            model.addAttribute("errorMessage",
                    "Your new password must be different from the temporary password.");
            model.addAttribute("candidateName", candidate.getCandidateName());

            return "change-password";
        }

        candidate.setPasswordHash(passwordEncoder.encode(newPassword));
        candidate.setMustChangePassword(false);

        candidateRepository.save(candidate);

        redirect.addFlashAttribute("successMessage",
                "Password changed successfully. Continue with email verification.");

        return "redirect:/email-verification";
    }
}
