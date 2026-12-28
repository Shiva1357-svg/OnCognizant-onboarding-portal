package com.onboardone.config;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class CandidateLoginSuccessHandler implements AuthenticationSuccessHandler {
    private final CandidateAccountRepository candidateRepository;

    public CandidateLoginSuccessHandler(CandidateAccountRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
            HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {
        HttpSession session = request.getSession();

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (isAdmin) {
            session.setAttribute("MFA_VERIFIED", true);
            response.sendRedirect(request.getContextPath() + "/admin");
            return;
        }

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(authentication.getName()).orElse(null);
        if (candidate == null) {
            response.sendRedirect(request.getContextPath() + "/login?error");
            return;
        }
     // Check whether candidate account is disabled
        if (!candidate.isEnabled()) {
            session.invalidate();
            response.sendRedirect(
                request.getContextPath() + "/login?disabled"
            );
            return;
        }

        if (candidate.isMustChangePassword()) {
            response.sendRedirect(request.getContextPath() + "/change-password");
            return;
        }
        if (!candidate.isRegistrationCompleted()) {
            response.sendRedirect(request.getContextPath() + "/login?registrationRequired");
            return;
        }

        // Email OTP is temporarily skipped; emailVerified is not checked here.
        if (!candidate.isTermsAccepted()) {
            response.sendRedirect(request.getContextPath() + "/terms");
            return;
        }

        // Microsoft Authenticator remains mandatory.
        if (!candidate.isMfaEnabled()) {
            response.sendRedirect(request.getContextPath() + "/mfa/setup");
            return;
        }

        session.setAttribute("MFA_VERIFIED", false);
        response.sendRedirect(request.getContextPath() + "/mfa/verify");
    }
}
