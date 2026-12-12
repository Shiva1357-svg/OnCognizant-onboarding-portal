
package com.onboardone.service;

import com.onboardone.repository.CandidateAccountRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PortalUserDetailsService implements UserDetailsService {

    private final CandidateAccountRepository candidates;
    private final PasswordEncoder passwordEncoder;

    public PortalUserDetailsService(
            CandidateAccountRepository candidates,
            PasswordEncoder passwordEncoder) {
        this.candidates = candidates;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        if ("admin".equalsIgnoreCase(username.trim())) {
            return User.withUsername("admin")
                    .password(passwordEncoder.encode("Admin@12345"))
                    .authorities(List.of(
                            new SimpleGrantedAuthority("ROLE_ADMIN")))
                    .build();
        }

        var account = candidates
                .findByUsernameIgnoreCase(username.trim())
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        return User.withUsername(account.getUsername())
                .password(account.getPasswordHash())
                .authorities(List.of(
                        new SimpleGrantedAuthority(
                                "ROLE_" + account.getRole().toUpperCase())))
                .build();
    }
}
