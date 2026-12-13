package com.onboardone.service;

import com.onboardone.repository.CandidateAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class PortalUserDetailsService implements UserDetailsService {

    private final CandidateAccountRepository candidates;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public PortalUserDetailsService(
            CandidateAccountRepository candidates,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.admin-email}") String adminEmail,
            @Value("${app.security.admin-password:}") String adminPassword) {
        this.candidates = candidates;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        this.adminPassword = adminPassword;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        String normalizedUsername = username == null
                ? ""
                : username.trim().toLowerCase(Locale.ROOT);

        // Admin can use the configured admin email (or the legacy "admin"
        // username) with form login when ADMIN_PASSWORD is configured.
        if (normalizedUsername.equals(adminEmail)
                || normalizedUsername.equals("admin")) {
            if (adminPassword == null || adminPassword.isBlank()) {
                throw new UsernameNotFoundException(
                        "Admin password login is not configured. Use the configured Microsoft admin account.");
            }

            return User.withUsername("admin")
                    .password(passwordEncoder.encode(adminPassword))
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
                    .build();
        }

        var account = candidates
                .findByUsernameIgnoreCase(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        String role = account.getRole() == null
                ? "CANDIDATE"
                : account.getRole().trim().toUpperCase(Locale.ROOT);

        return User.withUsername(account.getUsername())
                .password(account.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + role)))
                .build();
    }
}
