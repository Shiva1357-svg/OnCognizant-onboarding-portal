package com.onboardone.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.onboardone.model.BgvEducationDetails;

@Repository
public interface BgvEducationDetailsRepository
        extends JpaRepository<BgvEducationDetails, Long> {

    List<BgvEducationDetails> findByUsernameOrderByYearOfPassingDesc(
            String username);

    void deleteByUsername(String username);
}