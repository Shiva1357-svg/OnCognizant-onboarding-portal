
package com.onboardone.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.onboardone.model.CandidateAccount;

public interface CandidateAccountRepository
        extends JpaRepository<CandidateAccount, Long> {

    Optional<CandidateAccount> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    Optional<CandidateAccount> findByRegistrationTokenHash(String tokenHash);

    boolean existsByRegistrationTokenHash(String tokenHash);
}
