
package com.onboardone.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.onboardone.model.BgvCandidateDetails;

@Repository
public interface BgvCandidateDetailsRepository
        extends JpaRepository<BgvCandidateDetails, Long> {

    Optional<BgvCandidateDetails> findByUsername(String username);
}
