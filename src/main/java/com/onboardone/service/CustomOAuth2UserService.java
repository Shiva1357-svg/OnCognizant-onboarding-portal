
package com.onboardone.service;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;

@Service
public class CustomOAuth2UserService extends OidcUserService {

    private final CandidateAccountRepository candidates;
    private final String adminEmail;

    public CustomOAuth2UserService(
            CandidateAccountRepository candidates,
            @Value("${app.security.admin-email}") String adminEmail) {
        this.candidates = candidates;
        this.adminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request)
            throws OAuth2AuthenticationException {

        OidcUser user = super.loadUser(request);

        String email = user.getEmail();

        if (email == null || email.isBlank()) {
            email = user.getPreferredUsername();
        }

        if (email == null || email.isBlank()) {
            throw denied();
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        String role;
        String username;

        if (email.equals(adminEmail)) {
            role = "ROLE_ADMIN";
            username = "admin";
        } else {
            CandidateAccount account = candidates
                    .findByUsernameIgnoreCase(email)
                    .orElseThrow(this::denied);

            if (!"CANDIDATE".equalsIgnoreCase(account.getRole())) {
                throw denied();
            }

            role = "ROLE_CANDIDATE";
            username = account.getUsername();
        }

        return new PortalOidcUser(user, role, username);
    }

    private OAuth2AuthenticationException denied() {
        return new OAuth2AuthenticationException(
                new OAuth2Error("access_denied"),
                "Microsoft account is not registered in OnboardOne");
    }
}
