package com.onboardone.repository;
import com.onboardone.model.CandidateAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CandidateAccountRepository extends JpaRepository<CandidateAccount,Long>{ Optional<CandidateAccount> findByUsernameIgnoreCase(String username); boolean existsByUsernameIgnoreCase(String username); }
