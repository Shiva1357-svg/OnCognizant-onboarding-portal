package com.onboardone.config;

import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class MfaEnforcementFilter extends OncePerRequestFilter {
    private final CandidateAccountRepository candidateRepository;

    public MfaEnforcementFilter(CandidateAccountRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.equals("/")
                || path.equals("/login")
                || path.startsWith("/register")
                || path.startsWith("/oauth2/")
                || path.startsWith("/login/oauth2/")
                || path.startsWith("/css/")
                || path.startsWith("/images/")
                || path.startsWith("/documents/")
                || path.startsWith("/h2-console/")
                || path.equals("/error")
                || path.equals("/logout");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
        if (isAdmin) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean isCandidate = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_CANDIDATE"::equals);
        if (!isCandidate) {
            filterChain.doFilter(request, response);
            return;
        }

        CandidateAccount candidate = candidateRepository
                .findByUsernameIgnoreCase(authentication.getName()).orElse(null);
        if (candidate == null) {
            response.sendRedirect(request.getContextPath() + "/login?error");
            return;
        }

        String path = request.getServletPath();

        if (!candidate.isRegistrationCompleted()) {
            response.sendRedirect(request.getContextPath() + "/login?registrationRequired");
            return;
        }

        if (candidate.isMustChangePassword()) {
            if (path.equals("/change-password")) {
                filterChain.doFilter(request, response);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/change-password");
            return;
        }

        // Email OTP is temporarily skipped. Keep the email verification
        // controller/service intact so this stage can be re-enabled later.
        if (!candidate.isTermsAccepted()) {
            if (path.equals("/terms") || path.equals("/terms/accept")) {
                filterChain.doFilter(request, response);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/terms");
            return;
        }

        HttpSession session = request.getSession(false);
        boolean mfaVerified = session != null
                && Boolean.TRUE.equals(session.getAttribute("MFA_VERIFIED"));

        if (candidate.isMfaEnabled() && !mfaVerified) {
            if (path.equals("/mfa/verify")) {
                filterChain.doFilter(request, response);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/mfa/verify");
            return;
        }

        if (!candidate.isMfaEnabled()) {
            if (path.equals("/mfa/setup") || path.equals("/mfa/qr")
                    || path.equals("/mfa/enable")) {
                filterChain.doFilter(request, response);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/mfa/setup");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
