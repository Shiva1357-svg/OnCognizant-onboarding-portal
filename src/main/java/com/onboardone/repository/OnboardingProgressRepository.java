
package com.onboardone.repository;

import com.onboardone.model.OnboardingProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OnboardingProgressRepository
        extends JpaRepository<OnboardingProgress, Long> {

    Optional<OnboardingProgress> findByUsernameAndSection(
        String username, String section
    );

    void deleteByUsername(String username);
}
