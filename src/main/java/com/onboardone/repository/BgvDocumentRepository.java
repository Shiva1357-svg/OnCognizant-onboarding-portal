package com.onboardone.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.onboardone.model.BgvDocument;

@Repository
public interface BgvDocumentRepository extends JpaRepository<BgvDocument, Long> {

    List<BgvDocument> findByUsernameOrderByCreatedAtDesc(String username);

    List<BgvDocument> findByUsernameAndDocumentType(
            String username, String documentType);

    Optional<BgvDocument> findByIdAndUsername(Long id, String username);

    void deleteByUsername(String username);
}
