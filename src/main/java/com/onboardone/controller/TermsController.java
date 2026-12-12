
package com.onboardone.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;

@Controller
public class TermsController {

    private final CandidateAccountRepository candidateRepository;

    public TermsController(CandidateAccountRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @GetMapping("/terms")
    public String showTerms(
            Authentication authentication,
            Model model) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(authentication.getName())
                .orElse(null);

        if (candidate == null) {
            return "redirect:/login";
        }

        if (candidate.isMustChangePassword()) {
            return "redirect:/change-password";
        }

        if (candidate.isTermsAccepted()) {
            return "redirect:/mfa/setup";
        }

        model.addAttribute("candidateName", candidate.getCandidateName());

        return "terms";
    }

    @PostMapping("/terms/accept")
    public String acceptTerms(
            Authentication authentication,
            RedirectAttributes redirect) {

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(authentication.getName())
                .orElse(null);

        if (candidate == null) {
            return "redirect:/login";
        }

        if (candidate.isMustChangePassword()) {
            return "redirect:/change-password";
        }

        if (candidate.isTermsAccepted()) {
            return "redirect:/mfa/setup";
        }

        candidate.setTermsAccepted(true);
        candidateRepository.save(candidate);

        redirect.addFlashAttribute(
                "success",
                "Terms and conditions accepted successfully.");

        return "redirect:/mfa/setup";
    }
}
